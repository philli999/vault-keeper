package de.schoenrock.vaultkeeper.api;

import org.commonmark.node.AbstractVisitor;
import org.commonmark.node.Link;
import org.commonmark.node.Node;
import org.commonmark.node.Text;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Map;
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

        private static final Pattern WIKILINK =
                Pattern.compile("\\[\\[([^\\]|#]+)(?:#[^\\]|]*)?(?:\\|([^\\]]+))?]]");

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
                String target = matcher.group(1).strip();
                String display = matcher.group(2) != null ? matcher.group(2).strip() : target;
                String path = targets.get(target.toLowerCase(Locale.ROOT));

                if (path != null) {
                    // Ohne .md: Mit Dateiendung liefert der Webserver beim Neuladen nicht die Anwendung aus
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

    /** @param targets Ziel eines Wikilinks, kleingeschrieben, auf den Pfad der Notiz */
    public String render(String markdown, Map<String, String> targets) {
        Node document = parser.parse(markdown);
        document.accept(new WikilinkVisitor(targets));
        return renderer.render(document);
    }
}
