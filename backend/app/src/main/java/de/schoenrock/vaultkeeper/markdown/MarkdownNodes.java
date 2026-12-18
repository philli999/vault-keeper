package de.schoenrock.vaultkeeper.markdown;

import org.commonmark.node.AbstractVisitor;
import org.commonmark.node.Code;
import org.commonmark.node.Document;
import org.commonmark.node.Heading;
import org.commonmark.node.Node;
import org.commonmark.node.Text;

/** Hilfen für den Baum, den commonmark aus dem Markdown baut. */
final class MarkdownNodes {

    private MarkdownNodes() {
    }

    /** Entfernt eine Überschrift der Ebene 1 ganz am Anfang, wenn sie dem Titel der Notiz entspricht. */
    static void removeTitleHeading(Node document, String title) {
        if (title != null
                && document.getFirstChild() instanceof Heading heading
                && heading.getLevel() == 1
                && title.strip().equalsIgnoreCase(plainText(heading).strip())) {
            heading.unlink();
        }
    }

    /** Nur die Buchstaben eines Knotens, ohne Formatierung. */
    static String plainText(Node node) {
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

    /** Hängt alle Kinder von {@code from} an {@code to}; ein Knoten wandert dabei mit. */
    static void moveChildren(Node from, Node to) {
        Node child = from.getFirstChild();
        while (child != null) {
            Node next = child.getNext();
            to.appendChild(child);
            child = next;
        }
    }

    /** Der Abschnitt ab der Überschrift bis zur nächsten Überschrift derselben oder einer höheren Ebene. */
    static Node section(Node document, String heading) {
        Document result = new Document();
        Node node = document.getFirstChild();
        while (node != null && !(node instanceof Heading h && plainText(h).strip().equalsIgnoreCase(heading))) {
            node = node.getNext();
        }
        if (node == null) {
            return result;                                       // Überschrift gibt es nicht
        }
        int level = ((Heading) node).getLevel();
        do {
            Node next = node.getNext();
            result.appendChild(node);
            node = next;
        } while (node != null && !(node instanceof Heading h && h.getLevel() <= level));
        return result;
    }
}
