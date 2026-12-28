package de.schoenrock.vaultkeeper.vault;

import de.schoenrock.vaultkeeper.parser.BacklinkIndex;
import de.schoenrock.vaultkeeper.parser.LinkResolver;
import de.schoenrock.vaultkeeper.parser.ParseIssue;
import de.schoenrock.vaultkeeper.parser.ParsedNote;
import de.schoenrock.vaultkeeper.parser.Severity;

import java.time.Instant;
import java.util.Comparator;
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

    /**
     * Alle Fehler und Warnungen für die API: Fehler zuerst, dann nach Pfad.
     * Warnungen des Resolvers (doppelte Namen) gehören zu keiner einzelnen Notiz und stehen am Ende.
     */
    public List<IssueView> issueViews() {
        Stream<IssueView> fromNotes = notes.stream()
                .flatMap(note -> note.issues().stream()
                        .map(issue -> new IssueView(note.path(), note.title(), issue.severity(), issue.message())));

        Stream<IssueView> fromResolver = resolver.issues().stream()
                .map(issue -> new IssueView(null, null, issue.severity(), issue.message()));

        return Stream.concat(fromNotes, fromResolver)
                .sorted(BY_SEVERITY_THEN_PATH)
                .toList();
    }

    public List<IssueView> issueViews(String path) {
        return issueViews().stream()
                .filter(issue -> path.equals(issue.path()))
                .toList();
    }

    private static final Comparator<IssueView> BY_SEVERITY_THEN_PATH =
            Comparator.comparing(IssueView::severity).reversed()
                    .thenComparing(IssueView::path, Comparator.nullsLast(Comparator.naturalOrder()));
}