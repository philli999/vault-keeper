package de.schoenrock.vaultkeeper.parser;

import java.util.*;

public record ParsedNote(
        String path,                     // relativ zum Vault, immer mit /
        String title,                    // Dateiname ohne .md
        String category,                 // null, wenn keine
        Map<String, Object> frontmatter, // alle Felder, auch unbekannte
        String body,                     // Text ohne Frontmatter
        List<WikiLink> links,
        List<String> embeds,
        Set<String> tags,
        List<CodeBlock> codeBlocks,
        List<ParseIssue> issues) {

    public ParsedNote {
        links = List.copyOf(links);
        embeds = List.copyOf(embeds);
        codeBlocks = List.copyOf(codeBlocks);
        issues = List.copyOf(issues);
        tags = Collections.unmodifiableSet(new LinkedHashSet<>(tags)); // Set.copyOf hätte keine feste Reihenfolge
        frontmatter = Collections.unmodifiableMap(new LinkedHashMap<>(frontmatter));
    }

    public ParsedNote withIssue(ParseIssue issue) {
        List<ParseIssue> all = new ArrayList<>(issues);
        all.add(issue);
        return new ParsedNote(path, title, category, frontmatter, body,
                links, embeds, tags, codeBlocks, all);
    }
}