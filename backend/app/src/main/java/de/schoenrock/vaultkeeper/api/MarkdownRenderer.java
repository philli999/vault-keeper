package de.schoenrock.vaultkeeper.api;

import de.schoenrock.vaultkeeper.vault.AttachmentStore;
import org.commonmark.node.AbstractVisitor;
import org.commonmark.node.Code;
import org.commonmark.node.Emphasis;
import org.commonmark.node.Heading;
import org.commonmark.node.Image;
import org.commonmark.node.Link;
import org.commonmark.node.Node;
import org.commonmark.node.Text;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class MarkdownRenderer {

    private final Parser parser = Parser.builder().build();
    private final HtmlRenderer renderer = HtmlRenderer.builder()
            .escapeHtml(true)
            .sanitizeUrls(true)
            .percentEncodeUrls(true)
            .build();

    private static final class WikilinkVisitor extends AbstractVisitor {

        private final Map<String, String> targets;

        WikilinkVisitor(Map<String, String> targets) {
            this.targets = targets;
        }

        private static final Pattern WIKILINK = Pattern.compile(
                "(?<embed>!)?\\[\\[(?<target>[^\\]|#]+)(?:#[^\\]|]*)?(?:\\|(?<display>[^\\]]+))?]]");

        @Override
        public void visit(Text text) {
            String literal = text.getLiteral();
            Matcher matcher = WIKILINK.matcher(literal);
            if (!matcher.find()) {
                return;                                   // kein Wikilink, Knoten bleibt wie er ist
            }

            int last = 0;
            do {
                // 1. Text vor dem Wikilink
                if (matcher.start() > last) {
                    text.insertBefore(new Text(literal.substring(last, matcher.start())));
                }

                // 2. Der Wikilink selbst
                String target = matcher.group("target").strip();
                String display = matcher.group("display") != null ? matcher.group("display").strip() : target;
                boolean embed = matcher.group("embed") != null;
                String path = targets.get(target.toLowerCase(Locale.ROOT));

                if (embed && AttachmentStore.isImage(target)) {
                    Image image = new Image("/api/attachments/" + target, null);
                    image.appendChild(new Text(target));
                    text.insertBefore(image);
                } else if (path != null) {
                    Link link = new Link("/notes/" + path.replaceFirst("\\.md$", ""), null);
                    link.appendChild(new Text(display));
                    text.insertBefore(link);
                } else {
                    text.insertBefore(new Text(display));
                }

                last = matcher.end();
            } while (matcher.find());

            // 3. Text nach dem letzten Wikilink
            if (last < literal.length()) {
                text.insertBefore(new Text(literal.substring(last)));
            }

            text.unlink();                                // den alten Knoten entfernen
        }

    }

    /**
     * @param title Titel der Notiz; eine gleichlautende Überschrift ganz am Anfang wird weggelassen
     */
    public String render(String markdown, Map<String, String> targets, String title) {
        Node document = parser.parse(markdown);
        removeTitleHeading(document, title);
        document.accept(new WikilinkVisitor(targets));
        return renderer.render(document);
    }

    public String render(String markdown, Map<String, String> targets) {
        return render(markdown, targets, null);
    }

    private static void removeTitleHeading(Node document, String title) {
        if (title != null
                && document.getFirstChild() instanceof Heading heading
                && heading.getLevel() == 1
                && title.strip().equalsIgnoreCase(plainText(heading).strip())) {
            heading.unlink();
        }
    }

    private static String plainText(Node node) {
        StringBuilder text = new StringBuilder();
        node.accept(new AbstractVisitor() {
            @Override
            public void visit(Text t) {
                text.append(t.getLiteral());
            }

            @Override
            public void visit(Code c) {
                text.append(c.getLiteral());
            }
        });
        return text.toString();
    }
}
