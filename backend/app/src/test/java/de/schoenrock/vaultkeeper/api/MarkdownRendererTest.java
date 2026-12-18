package de.schoenrock.vaultkeeper.api;

import org.junit.jupiter.api.Test;

import java.util.Map;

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
}
