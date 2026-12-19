package de.schoenrock.vaultkeeper.markdown;

import org.commonmark.node.Heading;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

final class HeadingIds {

    private final Map<String, Integer> seen = new HashMap<>();

    /** Macht aus einem Überschriften-Text eine ID: kleingeschrieben, alles außer Buchstaben und Ziffern wird zu "-". */
    static String slug(String text) {
        String slug = text.strip().toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]+", "-")
                .replaceAll("(^-|-$)", "");
        return slug.isEmpty() ? "abschnitt" : slug;
    }

    String idFor(Heading heading) {
        String base = slug(MarkdownNodes.plainText(heading));
        int count = seen.merge(base, 1, Integer::sum);
        return count == 1 ? base : base + "-" + count;
    }
}
