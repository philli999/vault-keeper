package de.schoenrock.vaultkeeper.markdown;

import org.commonmark.node.*;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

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

    private static final Pattern BLOCK_ID = Pattern.compile("^(?<text>.*?)\\s*\\^(?<id>[\\w-]+)$", Pattern.DOTALL);

    /** Der Block mit der Marke ^id, ohne die Marke. Leer, wenn es ihn nicht gibt. */
    static Node block(Node document, String id) {
        Document result = new Document();
        Paragraph marked = findMarked(document, id);
        if (marked == null) {
            return result;
        }

        Text text = (Text) marked.getLastChild();
        String rest = BLOCK_ID.matcher(text.getLiteral()).replaceFirst("${text}");

        if (rest.isEmpty() && marked.getFirstChild() == text) {
            // Marke in eigener Zeile: gemeint ist der Block davor
            Node before = marked.getPrevious();
            if (before != null) {
                result.appendChild(before);
            }
        } else if (marked.getParent() instanceof ListItem item) {
            // Marke an einem Listenpunkt: nur dieser Punkt, in einer Liste derselben Art
            text.setLiteral(rest);
            ListBlock list = item.getParent() instanceof OrderedList ? new OrderedList() : new BulletList();
            list.appendChild(item);
            result.appendChild(list);
        } else {
            text.setLiteral(rest);
            result.appendChild(marked);
        }
        return result;
    }

    private static Paragraph findMarked(Node document, String id) {
        Paragraph[] found = new Paragraph[1];
        document.accept(new AbstractVisitor() {
            @Override
            public void visit(Paragraph paragraph) {
                if (found[0] == null
                        && paragraph.getLastChild() instanceof Text t
                        && BLOCK_ID.matcher(t.getLiteral()).matches()
                        && id.equals(BLOCK_ID.matcher(t.getLiteral()).replaceFirst("${id}"))) {
                    found[0] = paragraph;
                }
                visitChildren(paragraph);
            }
        });
        return found[0];
    }

    /** Entfernt Blockmarken wie ^wachen aus dem Text. */
    static void removeBlockIds(Node document) {
        document.accept(new AbstractVisitor() {
            @Override
            public void visit(Paragraph paragraph) {
                visitChildren(paragraph);
                if (paragraph.getLastChild() instanceof Text t) {
                    Matcher m = BLOCK_ID.matcher(t.getLiteral());
                    if (m.matches()) {
                        String rest = m.group("text");
                        if (rest.isEmpty()) {
                            t.unlink();
                        } else {
                            t.setLiteral(rest);
                        }
                    }
                }
                if (paragraph.getFirstChild() == null) {
                    paragraph.unlink();
                }
            }
        });
    }
}
