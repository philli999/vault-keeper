package de.schoenrock.vaultkeeper.vault;

import de.schoenrock.vaultkeeper.parser.BacklinkIndex;
import de.schoenrock.vaultkeeper.parser.LinkResolver;
import de.schoenrock.vaultkeeper.parser.ParseIssue;
import de.schoenrock.vaultkeeper.parser.ParsedNote;
import de.schoenrock.vaultkeeper.parser.VaultReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
public class VaultService {

    private static final Logger log = LoggerFactory.getLogger(VaultService.class);

    private final VaultReader reader;
    private final VaultProperties properties;
    private final ApplicationEventPublisher publisher;
    private volatile VaultSnapshot snapshot;

    public VaultService(VaultReader reader, VaultProperties properties, ApplicationEventPublisher publisher) {
        this.reader = reader;
        this.properties = properties;
        this.publisher = publisher;
    }

    @EventListener(ApplicationReadyEvent.class)
    public synchronized void load() {
        Instant start = Instant.now();
        Path vaultPath = properties.vaultPath();
        Path absolutePath = vaultPath.toAbsolutePath().normalize();
        if (!Files.isDirectory(vaultPath)) {
            throw new IllegalStateException("Vault-Ordner nicht gefunden: " + absolutePath);
        }

        List<ParsedNote> notes;
        try {
            notes = reader.read(vaultPath);
        } catch (IOException e) {
            throw new UncheckedIOException("Vault konnte nicht gelesen werden: " + absolutePath, e);
        }

        VaultSnapshot loaded = build(notes);
        this.snapshot = loaded;
        publisher.publishEvent(new VaultLoadedEvent(loaded));

        log.info("Vault geladen: {} Notizen, {} Warnungen, {} Fehler in {} ms",
                notes.size(), loaded.warnings(), loaded.errors(),
                Duration.between(start, loaded.loadedAt()).toMillis());
        for (ParsedNote note : notes) {
            for (ParseIssue issue : note.issues()) {
                log.debug("{}: {}", note.path(), issue.message());
            }
        }
        for (ParseIssue issue : loaded.resolver().issues()) {
            log.debug("{}", issue.message());
        }
    }

    public synchronized void apply(VaultChanges changes) {
        VaultSnapshot old = snapshot;
        if (old == null) {
            return; // load() liest gleich ohnehin alles
        }
        if (changes.fullReload()) {
            load();
            return;
        }
        Instant start = Instant.now();
        Path root = properties.vaultPath().toAbsolutePath().normalize();

        Map<String, ParsedNote> notes = new HashMap<>();
        old.notes().forEach(note -> notes.put(note.path(), note));
        Set<String> changed = new HashSet<>();
        Set<String> removed = new HashSet<>();

        for (Path file : changes.files()) {
            String path = reader.relativePath(root, file);
            if (Files.isRegularFile(file)) {
                ParsedNote note = reader.readNote(root, file);
                ParsedNote before = notes.put(path, note);
                if (!note.equals(before)) {
                    changed.add(path);
                }
            } else if (notes.remove(path) != null) {
                removed.add(path);
            }
        }

        VaultSnapshot updated = build(new ArrayList<>(notes.values()));
        Set<String> upserted = new HashSet<>(changed);
        upserted.addAll(affected(old, updated, changed));

        if (upserted.isEmpty() && removed.isEmpty()) {
            return;
        }
        snapshot = updated;
        publisher.publishEvent(new VaultChangedEvent(updated, upserted, removed));
        log.info("Vault aktualisiert: {} geändert, {} entfernt, {} betroffen in {} ms", changed.size(), removed.size(), upserted.size() - changed.size(), Duration.between(start, updated.loadedAt()).toMillis());
    }

    private VaultSnapshot build(List<ParsedNote> notes) {
        LinkResolver resolver = new LinkResolver(notes);
        BacklinkIndex backlinks = new BacklinkIndex(notes, resolver);
        return new VaultSnapshot(notes, resolver, backlinks, Instant.now());
    }

    public Optional<VaultSnapshot> snapshot() {
        return Optional.ofNullable(snapshot);
    }

    public VaultSnapshot current() {
        return snapshot().orElseThrow(
                () -> new IllegalStateException("Vault ist noch nicht geladen"));
    }

    private static Set<String> affected(VaultSnapshot old, VaultSnapshot updated, Set<String> changed) {
        Set<String> affectedNotes = new HashSet<>();
        for(ParsedNote note : updated.notes()){
            if(changed.contains(note.path())){
                continue;
            }
            if(!targets(old, note).equals(targets(updated, note))){
                affectedNotes.add(note.path());
            }
        }
        return affectedNotes;
    }

    private static List<String> targets(VaultSnapshot snapshot, ParsedNote note) {
        return note.links().stream()
                .map(link -> snapshot.resolver().resolve(note.path(), link).targetPath())
                .toList();
    }
}
