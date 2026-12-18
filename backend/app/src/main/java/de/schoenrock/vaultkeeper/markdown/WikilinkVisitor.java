package de.schoenrock.vaultkeeper.markdown;

import de.schoenrock.vaultkeeper.vault.AttachmentStore;
import org.commonmark.node.AbstractVisitor;
import org.commonmark.node.Image;
import org.commonmark.node.Link;
import org.commonmark.node.Text;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Macht aus Wikilinks im Text Links, aus eingebetteten Bildern Bilder. */
class WikilinkVisitor extends AbstractVisitor {

    private static final Pattern WIKILINK = Pattern.compile(
            "(?<embed>!)?\\[\\[(?<target>[^\\]|#]+)(?:#[^\\]|]*)?(?:\\|(?<display>[^\\]]+))?]]");

    private final Map<String, String> targets;

    /** @param targets Ziel eines Wikilinks, kleingeschrieben, auf den Pfad der Notiz */
    WikilinkVisitor(Map<String, String> targets) {
        this.targets = targets;
    }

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
