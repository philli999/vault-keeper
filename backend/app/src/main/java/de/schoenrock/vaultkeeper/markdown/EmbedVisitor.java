package de.schoenrock.vaultkeeper.markdown;

import de.schoenrock.vaultkeeper.vault.AttachmentStore;
import org.commonmark.node.AbstractVisitor;
import org.commonmark.node.Node;
import org.commonmark.node.Paragraph;
import org.commonmark.node.Text;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Ersetzt eine allein stehende Einbettung wie {@code ![[Kapitel 2#Tor]]} durch den Inhalt der Notiz. */
class EmbedVisitor extends AbstractVisitor {

    static final int MAX_DEPTH = 3;

    private static final Pattern EMBED = Pattern.compile(
            "^!\\[\\[(?<target>[^\\]|#^]+)(?:#\\^(?<block>[\\w-]+)|#(?<heading>[^\\]|^]+))?(?:\\|[^\\]]*)?]]$");

    private final MarkdownRenderer renderer;
    private final EmbedSource embeds;
    private final Deque<String> chain;

    /** @param chain Pfade der Notizen auf dem Weg hierher, gegen Endlosschleifen */
    EmbedVisitor(MarkdownRenderer renderer, EmbedSource embeds, Deque<String> chain) {
        this.renderer = renderer;
        this.embeds = embeds;
        this.chain = chain;
    }

    @Override
    public void visit(Paragraph paragraph) {
        if (!(paragraph.getFirstChild() instanceof Text text) || text.getNext() != null) {
            return;                                          // nur eine Einbettung allein in der Zeile
        }
        Matcher m = EMBED.matcher(text.getLiteral().strip());
        if (!m.matches() || AttachmentStore.isImage(m.group("target"))) {
            return;                                          // kein Embed, oder ein Bild
        }
        Optional<EmbeddedNote> found = embeds.load(m.group("target").strip());
        if (found.isEmpty()
                || chain.contains(found.get().path())
                || chain.size() >= MAX_DEPTH) {
            return;                                          // bleibt Link oder Text
        }
        EmbeddedNote note = found.get();
        String heading = m.group("heading") == null ? null : m.group("heading").strip();

        Deque<String> deeper = new ArrayDeque<>(chain);
        deeper.push(note.path());
        Node content = renderer.prepare(note.body(), note.targets(), note.title(), embeds, deeper);
        if (heading != null) {
            content = MarkdownNodes.section(content, heading);
        }

        String block = m.group("block");
        if (block != null) {
            content = MarkdownNodes.block(content, block);
        } else if (heading != null) {
            content = MarkdownNodes.section(content, heading);
        }
        if (content.getFirstChild() == null) {
            return;                                  // Block oder Überschrift nicht gefunden: bleibt ein Link
        }

        NoteEmbed box = new NoteEmbed(note.path(), note.title(), heading);
        MarkdownNodes.moveChildren(content, box);
        paragraph.insertBefore(box);
        paragraph.unlink();
    }
}
