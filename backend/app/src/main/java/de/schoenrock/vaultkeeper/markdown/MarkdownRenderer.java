package de.schoenrock.vaultkeeper.markdown;

import org.commonmark.Extension;
import org.commonmark.ext.gfm.tables.TablesExtension;
import org.commonmark.node.Node;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;

/**
 * Wandelt den Text einer Notiz in HTML um: Wikilinks, eingebettete Bilder und Notizen.
 * Die einzelnen Schritte stehen in eigenen Klassen dieses Pakets.
 */
@Component
public class MarkdownRenderer {

    private static final List<Extension> EXTENSIONS = List.of(TablesExtension.create());

    private final Parser parser = Parser.builder()
            .extensions(EXTENSIONS)
            .build();

    private final HtmlRenderer renderer = HtmlRenderer.builder()
            .extensions(EXTENSIONS)
            .escapeHtml(true)
            .sanitizeUrls(true)
            .percentEncodeUrls(true)
            .nodeRendererFactory(NoteEmbedRenderer::new)
            .nodeRendererFactory(CalloutRenderer::new)
            .build();

    /**
     * @param targets Ziel eines Wikilinks, kleingeschrieben, auf den Pfad der Notiz
     * @param title   Titel der Notiz; eine gleichlautende Überschrift ganz am Anfang wird weggelassen
     * @param embeds  liefert Notizen für Einbettungen wie {@code ![[Kapitel 2]]}
     */
    public String render(String markdown, Map<String, String> targets, String title, EmbedSource embeds) {
        Node document = prepare(markdown, targets, title, embeds, new ArrayDeque<>());
        MarkdownNodes.removeBlockIds(document);
        return renderer.render(document);
    }

    public String render(String markdown, Map<String, String> targets, String title) {
        return render(markdown, targets, title, EmbedSource.NONE);       // unverändert
    }

    public String render(String markdown, Map<String, String> targets) {
        return render(markdown, targets, null);                          // unverändert
    }

    /** Baut den fertig bearbeiteten Baum; auch für eingebettete Notizen, deshalb paketweit sichtbar. */
    Node prepare(String markdown, Map<String, String> targets, String title,
                 EmbedSource embeds, Deque<String> chain) {
        Node document = parser.parse(markdown);
        MarkdownNodes.removeTitleHeading(document, title);
        document.accept(new CalloutVisitor(parser));
        document.accept(new EmbedVisitor(this, embeds, chain));
        document.accept(new WikilinkVisitor(targets));
        return document;
    }
}
