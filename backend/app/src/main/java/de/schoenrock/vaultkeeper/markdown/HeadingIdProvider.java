package de.schoenrock.vaultkeeper.markdown;

import org.commonmark.node.Document;
import org.commonmark.node.Heading;
import org.commonmark.node.Node;
import org.commonmark.renderer.html.AttributeProvider;

import java.util.Map;

class HeadingIdProvider implements AttributeProvider {

    private final HeadingIds ids = new HeadingIds();

    @Override
    public void setAttributes(Node node, String tagName, Map<String, String> attributes) {
        if (node instanceof Heading heading && heading.getParent() instanceof Document) {
            attributes.put("id", ids.idFor(heading));
        }
    }
}
