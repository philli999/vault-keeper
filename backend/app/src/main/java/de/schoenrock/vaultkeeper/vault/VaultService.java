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
import java.util.List;
import java.util.Optional;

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
    public void load() {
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
        LinkResolver resolver = new LinkResolver(notes);
        BacklinkIndex backlinks = new BacklinkIndex(notes, resolver);
        Instant loadedAt = Instant.now();
        VaultSnapshot loaded = new VaultSnapshot(notes, resolver, backlinks, loadedAt);
        publisher.publishEvent(new VaultLoadedEvent(loaded));
        this.snapshot = loaded;

        log.info("Vault geladen: {} Notizen, {} Warnungen, {} Fehler in {} ms",
                notes.size(), loaded.warnings(), loaded.errors(),
                Duration.between(start, loadedAt).toMillis());
        for (ParsedNote note : notes) {
            for (ParseIssue issue : note.issues()) {
                log.debug("{}: {}", note.path(), issue.message());
            }
        }
        for (ParseIssue issue : resolver.issues()) {
            log.debug("{}", issue.message());
        }
    }

    public Optional<VaultSnapshot> snapshot() {
        return Optional.ofNullable(snapshot);
    }

    public VaultSnapshot current() {
        return snapshot().orElseThrow(
                () -> new IllegalStateException("Vault ist noch nicht geladen"));
    }

    public void apply(VaultChanges changes) {
        log.info("{} Dateien geändert, alles neu laden: {}", changes.files().size(), changes.fullReload());
    }
}
