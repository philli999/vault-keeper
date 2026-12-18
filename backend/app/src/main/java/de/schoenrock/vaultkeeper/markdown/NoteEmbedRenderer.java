package de.schoenrock.vaultkeeper.markdown;

import org.commonmark.node.Node;
import org.commonmark.renderer.NodeRenderer;
import org.commonmark.renderer.html.HtmlNodeRendererContext;
import org.commonmark.renderer.html.HtmlWriter;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Schreibt eine eingebettete Notiz als Rahmen mit ihrem Titel als Link. */
class NoteEmbedRenderer implements NodeRenderer {

    private final HtmlNodeRendererContext context;
    private final HtmlWriter html;

    NoteEmbedRenderer(HtmlNodeRendererContext context) {
        this.context = context;
        this.html = context.getWriter();
    }

    @Override
    public Set<Class<? extends Node>> getNodeTypes() {
        return Set.of(NoteEmbed.class);
    }

    @Override
    public void render(Node node) {
        NoteEmbed embed = (NoteEmbed) node;
        // Eigenes <a>: percentEncodeUrls gilt nur für Link-Knoten von commonmark, deshalb selbst kodieren
        String href = "/notes/" + UriUtils.encodePath(embed.path.replaceFirst("\\.md$", ""), StandardCharsets.UTF_8);

        Map<String, String> link = new LinkedHashMap<>();
        link.put("class", "note-embed-title");
        link.put("href", href);

        html.line();
        html.tag("div", Map.of("class", "note-embed"));
        html.tag("a", link);
        html.text(embed.heading == null ? embed.title : embed.title + " › " + embed.heading);
        html.tag("/a");
        for (Node child = embed.getFirstChild(); child != null; child = child.getNext()) {
            context.render(child);
        }
        html.tag("/div");
        html.line();
    }
}
