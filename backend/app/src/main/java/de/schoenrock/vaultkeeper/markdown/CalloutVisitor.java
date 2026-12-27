package de.schoenrock.vaultkeeper.markdown;

import org.commonmark.node.AbstractVisitor;
import org.commonmark.node.BlockQuote;
import org.commonmark.node.FencedCodeBlock;
import org.commonmark.node.HardLineBreak;
import org.commonmark.node.Node;
import org.commonmark.node.Paragraph;
import org.commonmark.node.SoftLineBreak;
import org.commonmark.node.Text;
import org.commonmark.parser.Parser;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Macht aus Callouts ({@code > [!warning] Titel}) und Blöcken des Admonition-Plugins
 * ({@code ```ad-warning}) einen {@link Callout}.
 */
class CalloutVisitor extends AbstractVisitor {

    private static final Pattern MARKER =
            Pattern.compile("^\\[!(?<type>[\\w-]+)(?:\\|[^]]*)?](?<fold>[+-]?)\\s*(?<title>.*)$");   // [!cards|4]: nach | folgen Optionen des Themes
    private static final Pattern AD_TITLE = Pattern.compile("^title:\\s*(.*)\\R?");

    /**
     * Callouts, die nur in Obsidian etwas zeigen: Ihre Werte stehen schon in der Frontmatter
     * und kommen dort über Dataview oder Meta-Bind hinein (E24).
     */
    private static final Set<String> OBSIDIAN_ONLY = Set.of("infobox", "cards");

    private final Parser parser;

    CalloutVisitor(Parser parser) {
        this.parser = parser;
    }

    @Override
    public void visit(BlockQuote quote) {
        visitChildren(quote);                                   // verschachtelte Callouts zuerst

        if (!(quote.getFirstChild() instanceof Paragraph first)
                || !(first.getFirstChild() instanceof Text marker)) {
            return;
        }
        Matcher m = MARKER.matcher(marker.getLiteral());
        if (!m.matches()) {
            return;                                             // normales Zitat
        }

        String type = m.group("type").toLowerCase(Locale.ROOT);
        if (OBSIDIAN_ONLY.contains(type)) {
            quote.unlink();
            return;
        }
        String title = m.group("title").isBlank() ? capitalize(type) : m.group("title").strip();
        Callout.Fold fold = switch (m.group("fold")) {
            case "-" -> Callout.Fold.CLOSED;
            case "+" -> Callout.Fold.OPEN;
            default -> Callout.Fold.NONE;
        };

        // Erste Zeile entfernen: den Marker und den Zeilenumbruch danach
        Node next = marker.getNext();
        marker.unlink();
        if (next instanceof SoftLineBreak || next instanceof HardLineBreak) {
            next.unlink();
        }
        if (first.getFirstChild() == null) {
            first.unlink();                                     // Absatz war nur die Titelzeile
        }

        Callout callout = new Callout(type, title, fold);
        MarkdownNodes.moveChildren(quote, callout);
        quote.insertBefore(callout);
        quote.unlink();
    }

    @Override
    public void visit(FencedCodeBlock block) {
        String info = block.getInfo() == null ? "" : block.getInfo().strip();
        if (!info.startsWith("ad-")) {
            return;                                             // normaler Codeblock
        }

        String type = info.substring(3).toLowerCase(Locale.ROOT);
        String content = block.getLiteral();
        String title = capitalize(type);

        Matcher t = AD_TITLE.matcher(content);
        if (t.find()) {
            title = t.group(1).strip();
            content = content.substring(t.end());
        }

        Callout callout = new Callout(type, title, Callout.Fold.NONE);
        Node inner = parser.parse(content);
        inner.accept(this);                                     // Callouts innerhalb der Admonition
        MarkdownNodes.moveChildren(inner, callout);
        block.insertBefore(callout);
        block.unlink();
    }

    private static String capitalize(String s) {
        return s.isEmpty() ? s : s.substring(0, 1).toUpperCase(Locale.ROOT) + s.substring(1);
    }
}
