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
                .contains("href=\"/notes/NPCs/Greta.md\"")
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
                .contains("href=\"/notes/NPCs/Elsa%20Brandt.md\"");
    }

    @Test
    void removesJavascriptLinks() {
        assertThat(renderer.render("[Klick](javascript:alert(1))", targets))
                .doesNotContain("javascript:");
    }
}
