package de.schoenrock.vaultkeeper.vault;

import de.schoenrock.vaultkeeper.parser.BacklinkIndex;
import de.schoenrock.vaultkeeper.parser.LinkResolver;
import de.schoenrock.vaultkeeper.parser.ParseIssue;
import de.schoenrock.vaultkeeper.parser.ParsedNote;
import de.schoenrock.vaultkeeper.parser.Severity;
import de.schoenrock.vaultkeeper.parser.VaultReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

@Service
public class VaultService {

    private static final Logger log = LoggerFactory.getLogger(VaultService.class);

    private final VaultReader reader;
    private final VaultProperties properties;
    private volatile VaultSnapshot snapshot;

    public VaultService(VaultReader reader, VaultProperties properties) {
        this.reader = reader;
        this.properties = properties;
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
        this.snapshot = new VaultSnapshot(notes, resolver, backlinks, loadedAt);

        List<ParseIssue> issues = Stream.concat(
                        notes.stream().flatMap(note -> note.issues().stream()),
                        resolver.issues().stream())
                .toList();
        long errors = issues.stream()
                .filter(issue -> issue.severity() == Severity.ERROR)
                .count();
        long warnings = issues.size() - errors;
        log.info("Vault geladen: {} Notizen, {} Warnungen, {} Fehler in {} ms",
                notes.size(), warnings, errors, Duration.between(start, loadedAt).toMillis());
        for (ParsedNote note : notes) {
            for (ParseIssue issue : note.issues()) {
                log.debug("{}: {}", note.path(), issue.message());
            }
        }
        for (ParseIssue issue : resolver.issues()) {
            log.debug("{}", issue.message());
        }
    }

    public VaultSnapshot current() {
        if (snapshot == null) {
            throw new IllegalStateException("Vault ist noch nicht geladen");
        }
        return snapshot;
    }
}