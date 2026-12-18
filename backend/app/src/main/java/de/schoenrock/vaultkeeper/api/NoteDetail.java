package de.schoenrock.vaultkeeper.api;

import java.util.List;
import java.util.Map;
import java.util.Set;

public record NoteDetail(
        String path,
        String title,
        String category,
        Map<String, Object> frontmatter,
        Set<String> tags,
        String html,
        List<LinkView> links,
        List<NoteRef> backlinks,
        List<String> embeds) {
}
