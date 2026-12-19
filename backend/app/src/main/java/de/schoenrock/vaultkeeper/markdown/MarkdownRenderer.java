package de.schoenrock.vaultkeeper.markdown;

import org.commonmark.Extension;
import org.commonmark.ext.gfm.tables.TablesExtension;
import org.commonmark.node.Heading;
import org.commonmark.node.Node;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.ArrayList;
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
            .attributeProviderFactory(context -> new HeadingIdProvider())
            .build();

    /**
     * Bis zu dieser Ebene kommen Überschriften ins Inhaltsverzeichnis.
     */
    private static final int TOC_MAX_LEVEL = 3;

    /**
     * Rendert eine Notiz zu HTML und liefert ihr Inhaltsverzeichnis mit.
     *
     * @param targets Ziel eines Wikilinks, kleingeschrieben, auf den Pfad der Notiz
     * @param title   Titel der Notiz; eine gleichlautende Überschrift ganz am Anfang wird weggelassen,
     *                {@code null} lässt alle Überschriften stehen
     * @param embeds  liefert Notizen für Einbettungen wie {@code ![[Kapitel 2]]}
     */
    public RenderedNote render(String markdown, Map<String, String> targets, String title, EmbedSource embeds) {
        Node document = prepare(markdown, targets, title, embeds, new ArrayDeque<>());
        MarkdownNodes.removeBlockIds(document);
        return new RenderedNote(renderer.render(document), tableOfContents(document));
    }

    /**
     * Baut den fertig bearbeiteten Baum; auch für eingebettete Notizen, deshalb paketweit sichtbar.
     */
    Node prepare(String markdown, Map<String, String> targets, String title,
                 EmbedSource embeds, Deque<String> chain) {
        Node document = parser.parse(markdown);
        MarkdownNodes.removeTitleHeading(document, title);
        document.accept(new CalloutVisitor(parser));
        document.accept(new EmbedVisitor(this, embeds, chain));
        document.accept(new WikilinkVisitor(targets));
        return document;
    }

    /**
     * Sammelt die Überschriften auf oberster Ebene, in derselben Reihenfolge und mit demselben
     * Zähler wie der {@link HeadingIdProvider}. Nur so passen die IDs zu denen im HTML.
     */
    private static List<TocEntry> tableOfContents(Node document) {
        HeadingIds ids = new HeadingIds();
        List<TocEntry> toc = new ArrayList<>();
        for (Node child = document.getFirstChild(); child != null; child = child.getNext()) {
            if (child instanceof Heading heading) {
                String id = ids.idFor(heading);              // für jede Überschrift, auch die tieferen
                if (heading.getLevel() <= TOC_MAX_LEVEL) {
                    toc.add(new TocEntry(heading.getLevel(), MarkdownNodes.plainText(heading).strip(), id));
                }
            }
        }
        return toc;
    }
}
