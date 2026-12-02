package de.schoenrock.vaultkeeper.parser;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BacklinkIndex {

    private final Map<String, List<ResolvedLink>> byTarget = new HashMap<>();

    /**
     * Löst alle Links aller Notizen auf und ordnet sie ihrem Ziel zu. Unaufgelöste Links
     * und Verweise einer Notiz auf sich selbst sind keine Backlinks (Entscheidung E9).
     * Die Notizen werden nach Pfad sortiert, damit die Reihenfolge immer gleich ist.
     */
    public BacklinkIndex(List<ParsedNote> notes, LinkResolver resolver) {
        List<ParsedNote> sorted = notes.stream()
                .sorted(Comparator.comparing(ParsedNote::path))
                .toList();
        for (ParsedNote note : sorted) {
            for (WikiLink link : note.links()) {
                ResolvedLink resolved = resolver.resolve(note.path(), link);
                if (resolved.isResolved() && !resolved.targetPath().equals(note.path())) {
                    byTarget.computeIfAbsent(resolved.targetPath(), _ -> new ArrayList<>())
                            .add(resolved);
                }
            }
        }
    }

    /** Alle Links, die auf diese Notiz zeigen, mit Feld und Überschrift. */
    public List<ResolvedLink> incoming(String targetPath) {
        return List.copyOf(byTarget.getOrDefault(targetPath, List.of()));
    }

    /** Jede Notiz, die auf diese Notiz verweist, genau einmal, sortiert. */
    public List<String> sources(String targetPath) {
        return incoming(targetPath).stream()
                .map(ResolvedLink::sourcePath)
                .distinct()
                .sorted()
                .toList();
    }
}
