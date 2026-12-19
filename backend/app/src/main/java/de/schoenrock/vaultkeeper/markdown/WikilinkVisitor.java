package de.schoenrock.vaultkeeper.markdown;

import de.schoenrock.vaultkeeper.vault.AttachmentStore;
import org.commonmark.node.AbstractVisitor;
import org.commonmark.node.Image;
import org.commonmark.node.Link;
import org.commonmark.node.Text;

import java.util.Locale;
import java.util.Map;
import java.util.StringJoiner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Macht aus Wikilinks im Text Links, aus eingebetteten Bildern Bilder. */
class WikilinkVisitor extends AbstractVisitor {

    private static final Pattern WIKILINK = Pattern.compile(
            "(?<embed>!)?\\[\\[(?<target>[^\\]|#]+)(?:#(?<heading>[^\\]|]*))?(?:\\|(?<display>[^\\]]+))?]]");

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
            String heading = matcher.group("heading");
            String display = matcher.group("display") != null
                    ? matcher.group("display").strip()
                    : displayOf(target, heading);
            boolean embed = matcher.group("embed") != null;
            String path = targets.get(target.toLowerCase(Locale.ROOT));

            if (embed && AttachmentStore.isImage(target)) {
                Image image = new Image("/api/attachments/" + target, null);
                image.appendChild(new Text(target));
                text.insertBefore(image);
            } else if (path != null) {
                // Ohne .md: Mit Dateiendung liefert der Webserver beim Neuladen nicht die Anwendung aus
                Link link = new Link("/notes/" + path.replaceFirst("\\.md$", "") + fragmentOf(heading), null);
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

    /** "#Geschichte" → "#geschichte". Bei Blockverweisen (#^id) gibt es kein Fragment, Blöcke haben keine ID. */
    private static String fragmentOf(String heading) {
        if (heading == null || heading.isBlank() || heading.startsWith("^")) {
            return "";
        }
        // Obsidian erlaubt verschachtelte Überschriften: [[Notiz#Kapitel#Abschnitt]] → der letzte Teil zählt
        String last = heading.substring(heading.lastIndexOf('#') + 1);
        return "#" + HeadingIds.slug(last);
    }

    /** Anzeige ohne Alias wie in Obsidian: [[Dornbach#Geschichte#Gründung]] → "Dornbach > Geschichte > Gründung". */
    private static String displayOf(String target, String heading) {
        if (heading == null || heading.isBlank()) {
            return target;
        }
        StringJoiner display = new StringJoiner(" > ").add(target);
        for (String part : heading.split("#")) {
            if (!part.isBlank()) {
                display.add(part.strip());
            }
        }
        return display.toString();
    }
}
