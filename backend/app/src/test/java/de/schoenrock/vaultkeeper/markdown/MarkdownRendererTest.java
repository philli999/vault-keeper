package de.schoenrock.vaultkeeper.markdown;

import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class MarkdownRendererTest {

    private final MarkdownRenderer renderer = new MarkdownRenderer();
    private final Map<String, String> targets = Map.of("greta", "NPCs/Greta.md");

    @Test
    void escapesRawHtml() {
        assertThat(renderer.render("<script>alert(1)</script>", targets))
                .doesNotContain("<script>")
                .contains("&lt;script&gt;");
    }

    @Test
    void rendersResolvedWikilinkAsLink() {
        assertThat(renderer.render("Hier wohnt [[Greta|die Müllerin]].", targets))
                .contains("href=\"/notes/NPCs/Greta\"")
                .contains(">die Müllerin</a>");
    }

    @Test
    void rendersUnresolvedWikilinkAsText() {
        assertThat(renderer.render("Hier wohnt [[Gerd Müller]].", targets)).contains("Hier wohnt Gerd Müller");
    }

    @Test
    void keepsWikilinkInInlineCode() {
        assertThat(renderer.render("Schreib `[[Greta]]` für einen Link.", targets))
                .contains("<code>[[Greta]]</code>")
                .doesNotContain("<a ");
    }

    @Test
    void encodesSpacesInLinkTarget() {
        Map<String, String> withSpace = Map.of("elsa brandt", "NPCs/Elsa Brandt.md");

        assertThat(renderer.render("Frag [[Elsa Brandt]].", withSpace))
                .contains("href=\"/notes/NPCs/Elsa%20Brandt\"");
    }

    @Test
    void removesJavascriptLinks() {
        assertThat(renderer.render("[Klick](javascript:alert(1))", targets))
                .doesNotContain("javascript:");
    }

    @Test
    void dropsHeadingThatRepeatsTitle() {
        assertThat(renderer.render("# Dornbach\n\nGrenzdorf.", targets, "Dornbach"))
                .doesNotContain("<h1>")
                .contains("<p>Grenzdorf.</p>");
    }

    @Test
    void keepsHeadingWithOtherText() {
        assertThat(renderer.render("# Geschichte\n\nText.", targets, "Dornbach"))
                .contains("<h1>Geschichte</h1>");
    }

    @Test
    void keepsTitleHeadingLaterInText() {
        assertThat(renderer.render("Einleitung.\n\n# Dornbach", targets, "Dornbach"))
                .contains("<h1>Dornbach</h1>");
    }

    @Test
    void keepsSmallerHeadingWithTitle() {
        assertThat(renderer.render("## Dornbach", targets, "Dornbach"))
                .contains("<h2>Dornbach</h2>");
    }

    @Test
    void rendersImageEmbedAsImage() {
        assertThat(renderer.render("![[Karte von Dornbach.png]]", targets))
                .contains("<img src=\"/api/attachments/Karte%20von%20Dornbach.png\"")
                .contains("alt=\"Karte von Dornbach.png\"")
                .doesNotContain("!");
    }

    @Test
    void rendersNoteEmbedAsLink() {
        assertThat(renderer.render("![[Greta]]", targets))
                .contains("href=\"/notes/NPCs/Greta\"")
                .doesNotContain("!");
    }

    @Test
    void rendersUnresolvedEmbedWithoutExclamationMark() {
        assertThat(renderer.render("![[Gibt es nicht]]", targets))
                .contains("Gibt es nicht")
                .doesNotContain("!");
    }

    @Test
    void keepsExclamationMarkInNormalText() {
        assertThat(renderer.render("Achtung! Hier wohnt [[Greta]].", targets))
                .contains("Achtung!");
    }

    @Test
    void rendersEachWikilinkOnce() {
        assertThat(renderer.render("Hier wohnt [[Greta]].", targets))
                .isEqualTo("<p>Hier wohnt <a rel=\"nofollow\" href=\"/notes/NPCs/Greta\">Greta</a>.</p>\n");
    }

    private final Map<String, EmbeddedNote> notes = Map.of(
            "wachen", new EmbeddedNote("Encounter/Wachen.md", "Wachen",
                    "# Wachen\n\nZwei [[Greta|Wachen]] am Tor.", Map.of("greta", "NPCs/Greta.md")),
            "kapitel", new EmbeddedNote("Abenteuer/Kapitel.md", "Kapitel",
                    "## Ankunft\n\nRegen.\n\n## Tor\n\nGeschlossen.\n\n## Mine\n\nDunkel.", Map.of()),
            "a", new EmbeddedNote("A.md", "A", "![[B]]", Map.of()),
            "b", new EmbeddedNote("B.md", "B", "![[A]]", Map.of()),
            "blöcke", new EmbeddedNote("Abenteuer/Bloecke.md", "Blöcke",
                    "Erster Absatz.\n\nZweiter Absatz. ^zwei\n\n- eins\n- mitte ^punkt\n- drei\n\n> Ein Zitat\n\n^zitat\n\nLetzter.",
                    Map.of()),
            "tabelle", new EmbeddedNote("Abenteuer/Tabelle.md", "Tabelle",
                    "| A | B |\n| --- | --- |\n| 1 | 2 |\n\n^werte\n\nDanach.",
                    Map.of()));

    private final EmbedSource embeds = target -> Optional.ofNullable(notes.get(target.toLowerCase(Locale.ROOT)));

    @Test
    void embedsWholeNote() {
        assertThat(renderer.render("![[Wachen]]", Map.of(), null, embeds))
                .contains("class=\"note-embed\"")
                .contains("href=\"/notes/Encounter/Wachen\"")
                .contains("Zwei")
                .doesNotContain("<h1>Wachen</h1>");
    }

    @Test
    void resolvesLinksInsideEmbedWithItsOwnTargets() {
        assertThat(renderer.render("![[Wachen]]", Map.of(), null, embeds))
                .contains("href=\"/notes/NPCs/Greta\"");
    }

    @Test
    void embedsOnlyTheSection() {
        assertThat(renderer.render("![[Kapitel#Tor]]", Map.of(), null, embeds))
                .contains("Geschlossen")
                .doesNotContain("Regen")
                .doesNotContain("Dunkel");
    }

    @Test
    void stopsAtCycles() {
        String html = renderer.render("![[A]]", Map.of(), null, embeds);

        assertThat(html.split("class=\"note-embed\"", -1)).hasSize(3);   // A und darin B, dann Schluss
    }

    @Test
    void keepsEmbedInSentenceAsLink() {
        assertThat(renderer.render("Siehe ![[Greta]] dort.", targets, null, embeds))
                .contains("href=\"/notes/NPCs/Greta\"")
                .doesNotContain("note-embed");
    }

    @Test
    void showsUnknownEmbedAsText() {
        assertThat(renderer.render("![[Gibt es nicht]]", targets, null, embeds))
                .contains("Gibt es nicht")
                .doesNotContain("note-embed");
    }

    @Test
    void rendersCallout() {
        assertThat(renderer.render("> [!warning] Falle\n> Pfeile aus der Wand.", targets))
                .contains("class=\"callout callout-warning\"")
                .contains(">Falle<")
                .contains("<p>Pfeile aus der Wand.</p>")
                .doesNotContain("<blockquote>")
                .doesNotContain("[!warning]");
    }

    @Test
    void usesTypeAsTitleWhenMissing() {
        assertThat(renderer.render("> [!tip]\n> Text", targets)).contains(">Tip<");
    }

    @Test
    void rendersFoldableCallouts() {
        assertThat(renderer.render("> [!note]- Zu\n> Text", targets))
                .contains("<details class=\"callout callout-note\">");
        assertThat(renderer.render("> [!note]+ Auf\n> Text", targets))
                .contains("<details class=\"callout callout-note\" open=\"\">");
    }

    @Test
    void rendersMarkdownAndLinksInsideCallout() {
        assertThat(renderer.render("> [!info]\n> **Wichtig:** frag [[Greta]]", targets))
                .contains("<strong>Wichtig:</strong>")
                .contains("href=\"/notes/NPCs/Greta\"");
    }

    @Test
    void keepsNormalQuote() {
        assertThat(renderer.render("> Nur ein Zitat", targets))
                .contains("<blockquote>")
                .doesNotContain("callout");
    }

    @Test
    void escapesCalloutTitle() {
        assertThat(renderer.render("> [!note] <script>alert(1)</script>\n> Text", targets))
                .doesNotContain("<script>")
                .contains("&lt;script&gt;");
    }

    @Test
    void rendersNestedCallouts() {
        String html = renderer.render("> [!note] Außen\n> > [!tip] Innen\n> > Text", targets);

        assertThat(html.split("class=\"callout ", -1)).hasSize(3);
    }

    @Test
    void rendersAdmonition() {
        assertThat(renderer.render("```ad-warning\ntitle: Falle\nPfeile aus **der Wand**.\n```", targets))
                .contains("class=\"callout callout-warning\"")
                .contains(">Falle<")
                .contains("<strong>der Wand</strong>")
                .doesNotContain("<code");
    }

    @Test
    void keepsNormalCodeBlock() {
        assertThat(renderer.render("```java\nint x = 1;\n```", targets))
                .contains("<code class=\"language-java\">")
                .doesNotContain("callout");
    }

    @Test
    void rendersTable() {
        assertThat(renderer.render("| Gegner | Anzahl |\n| --- | ---: |\n| [[Greta]] | 3 |", targets))
                .contains("<table>")
                .contains("<th>Gegner</th>")
                .contains("href=\"/notes/NPCs/Greta\"")
                .contains("align=\"right\"");
    }

    @Test
    void embedsTableByBlockId() {
        assertThat(renderer.render("![[Tabelle#^werte]]", Map.of(), null, embeds))
                .contains("<table>")
                .doesNotContain("Danach");
    }
}
