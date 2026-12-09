package de.schoenrock.vaultkeeper.vault;

import de.schoenrock.vaultkeeper.parser.BacklinkIndex;
import de.schoenrock.vaultkeeper.parser.LinkResolver;
import de.schoenrock.vaultkeeper.parser.ParseIssue;
import de.schoenrock.vaultkeeper.parser.ParsedNote;
import de.schoenrock.vaultkeeper.parser.Severity;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public record VaultSnapshot(
        List<ParsedNote> notes,
        LinkResolver resolver,
        BacklinkIndex backlinks,
        Instant loadedAt) {

    public VaultSnapshot {
        notes = List.copyOf(notes);
    }

    public List<ParseIssue> issues() {
        return Stream.concat(
                        notes.stream().flatMap(note -> note.issues().stream()),
                        resolver.issues().stream())
                .toList();
    }

    public long count(Severity severity) {
        return issues().stream()
                .filter(issue -> issue.severity() == severity)
                .count();
    }

    public Optional<ParsedNote> find(String path) {
        return notes.stream()
                .filter(note -> note.path().equals(path))
                .findFirst();
    }



    public long errors() {
        return count(Severity.ERROR);
    }

    public long warnings() {
        return count(Severity.WARNING);
    }
}