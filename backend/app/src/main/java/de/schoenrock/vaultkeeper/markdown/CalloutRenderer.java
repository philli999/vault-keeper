package de.schoenrock.vaultkeeper.markdown;

import org.commonmark.node.Node;
import org.commonmark.renderer.NodeRenderer;
import org.commonmark.renderer.html.HtmlNodeRendererContext;
import org.commonmark.renderer.html.HtmlWriter;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Schreibt ein Callout als Kasten; einklappbare als {@code <details>}. */
class CalloutRenderer implements NodeRenderer {

    private final HtmlNodeRendererContext context;
    private final HtmlWriter html;

    CalloutRenderer(HtmlNodeRendererContext context) {
        this.context = context;
        this.html = context.getWriter();
    }

    @Override
    public Set<Class<? extends Node>> getNodeTypes() {
        return Set.of(Callout.class);
    }

    @Override
    public void render(Node node) {
        Callout callout = (Callout) node;
        boolean foldable = callout.fold != Callout.Fold.NONE;
        String outer = foldable ? "details" : "div";
        String head = foldable ? "summary" : "div";

        Map<String, String> attrs = new LinkedHashMap<>();
        attrs.put("class", "callout callout-" + callout.type);
        if (callout.fold == Callout.Fold.OPEN) {
            attrs.put("open", "");
        }

        html.line();
        html.tag(outer, attrs);
        html.tag(head, Map.of("class", "callout-title"));
        html.text(callout.title);
        html.tag("/" + head);
        html.tag("div", Map.of("class", "callout-content"));
        for (Node child = callout.getFirstChild(); child != null; child = child.getNext()) {
            context.render(child);
        }
        html.tag("/div");
        html.tag("/" + outer);
        html.line();
    }
}