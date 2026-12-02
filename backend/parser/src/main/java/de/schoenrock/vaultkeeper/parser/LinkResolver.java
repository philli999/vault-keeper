package de.schoenrock.vaultkeeper.parser;

import java.util.*;

public class LinkResolver {

    private final Map<String, ParsedNote> byTitle = new HashMap<>();
    private final Map<String, ParsedNote> byAlias = new HashMap<>();
    private final List<ParseIssue> issues = new ArrayList<>();

    /**
     * Baut den Index. Die Notizen werden nach Pfad sortiert, damit bei doppelten Namen
     * immer dieselbe Notiz gewinnt, egal in welcher Reihenfolge sie übergeben wurden.
     */
    public LinkResolver(List<ParsedNote> notes) {
        List<ParsedNote> sorted = notes.stream()
                .sorted(Comparator.comparing(ParsedNote::path))
                .toList();
        for (ParsedNote note : sorted) {
            register(byTitle, note.title(), note);
            for (String alias : aliasesOf(note)) {
                register(byAlias, alias, note);
            }
        }
    }

    private static String key(String name){
        return name.strip().toLowerCase(Locale.ROOT);
    }

    private void register(Map<String, ParsedNote> map, String name, ParsedNote note){
        ParsedNote previous = map.putIfAbsent(key(name), note);
        if (previous != null && !previous.path().equals(note.path())) {
            issues.add(new ParseIssue(Severity.WARNING,
                    "Name " + name + " ist mehrfach vergeben: " + previous.path()
                            + " und " + note.path() + ", verwendet wird " + previous.path()));
        }
    }

    public ResolvedLink resolve(String sourcePath, WikiLink link) {
        String key = key(link.target());

        ParsedNote target = byTitle.get(key);
        if (target == null) {
            target = byAlias.get(key);
        }

        return new ResolvedLink(sourcePath, link, target == null ? null : target.path());
    }

    private static List<String> aliasesOf(ParsedNote note) {
        List<String> aliases = new ArrayList<>();
        switch (note.frontmatter().get("aliases")) {
            case String s -> addAlias(s, aliases);
            case List<?> list -> {
                for (Object element : list) {
                    if (element instanceof String s) {
                        addAlias(s, aliases);
                    }
                }
            }
            case null, default -> { }
        }
        return aliases;
    }

    private static void addAlias(String alias, List<String> aliases) {
        if (!alias.isBlank()) {
            aliases.add(alias.strip());
        }
    }

    public List<ParseIssue> issues() {
        return List.copyOf(issues);
    }
}
