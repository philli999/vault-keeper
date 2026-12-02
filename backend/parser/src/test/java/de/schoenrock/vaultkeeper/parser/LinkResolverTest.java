package de.schoenrock.vaultkeeper.parser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LinkResolverTest {

    // muss vor resolver stehen, weil Felder in dieser Reihenfolge angelegt werden
    private final NoteParser parser = new NoteParser();

    private final LinkResolver resolver = new LinkResolver(List.of(
            note("Orte/Dornbach.md", "# Dornbach"),
            note("NPCs/Varek der Graue.md", """
                    ---
                    aliases: [Der Graue]
                    ---
                    """),
            note("NPCs/Elsa Brandt.md", """
                    ---
                    aliases: Hauptfrau Brandt
                    ---
                    """)));

    @ParameterizedTest
    @CsvSource(delimiter = ';', textBlock = """
            Dornbach            ; Orte/Dornbach.md
            dornbach            ; Orte/Dornbach.md
            Der Graue           ; NPCs/Varek der Graue.md
            Hauptfrau Brandt    ; NPCs/Elsa Brandt.md
            Der Verlorene Turm  ;
            """)
    void loestZielAuf(String target, String expectedPath) {
        var resolved = resolver.resolve("Test.md", new WikiLink(target, null, null, null));

        assertThat(resolved.targetPath()).isEqualTo(expectedPath);
    }

    @Test
    void ergebnisEnthaeltQuelleUndLink() {
        var link = new WikiLink("Dornbach", null, null, "location");

        var resolved = resolver.resolve("NPCs/Elsa Brandt.md", link);

        assertThat(resolved.sourcePath()).isEqualTo("NPCs/Elsa Brandt.md");
        assertThat(resolved.link()).isEqualTo(link);
        assertThat(resolved.isResolved()).isTrue();
    }

    @Test
    void unaufgeloesterLinkIstNichtResolved() {
        var resolved = resolver.resolve("Test.md", new WikiLink("Der Verlorene Turm", null, null, null));

        assertThat(resolved.isResolved()).isFalse();
    }

    @Test
    void linkMitUeberschriftFuehrtZurNotiz() {
        var resolved = resolver.resolve("Test.md", new WikiLink("Dornbach", "Geschichte", null, null));

        assertThat(resolved.targetPath()).isEqualTo("Orte/Dornbach.md");
        assertThat(resolved.link().heading()).isEqualTo("Geschichte");
    }

    @Test
    void keineWarnungenOhneKonflikte() {
        assertThat(resolver.issues()).isEmpty();
    }

    @Test
    void titelSchlaegtAlias() {
        var resolver = new LinkResolver(List.of(
                note("Gegenstände/Topf.md", """
                        ---
                        aliases: [Kessel]
                        ---
                        """),
                note("Orte/Kessel.md", "# Kessel")));

        var resolved = resolver.resolve("Test.md", new WikiLink("Kessel", null, null, null));

        assertThat(resolved.targetPath()).isEqualTo("Orte/Kessel.md");
    }

    @Test
    void doppelterTitelErgibtWarnungUndErsterPfadGewinnt() {
        // absichtlich nicht sortiert übergeben: der Resolver sortiert selbst
        var resolver = new LinkResolver(List.of(
                note("Orte/Kessel.md", "# Kessel"),
                note("Gegenstände/Kessel.md", "# Kessel")));

        var resolved = resolver.resolve("Test.md", new WikiLink("Kessel", null, null, null));

        assertThat(resolved.targetPath()).isEqualTo("Gegenstände/Kessel.md");
        assertThat(resolver.issues()).singleElement().satisfies(issue -> {
            assertThat(issue.severity()).isEqualTo(Severity.WARNING);
            assertThat(issue.message()).contains("Gegenstände/Kessel.md", "Orte/Kessel.md");
        });
    }

    @Test
    void gleicherAliasBeiZweiNotizenErgibtWarnung() {
        var resolver = new LinkResolver(List.of(
                note("NPCs/B.md", """
                        ---
                        aliases: [Der Fremde]
                        ---
                        """),
                note("NPCs/A.md", """
                        ---
                        aliases: [der fremde]
                        ---
                        """)));

        var resolved = resolver.resolve("Test.md", new WikiLink("Der Fremde", null, null, null));

        assertThat(resolved.targetPath()).isEqualTo("NPCs/A.md");
        assertThat(resolver.issues()).extracting(ParseIssue::severity).containsExactly(Severity.WARNING);
    }

    @Test
    void gleicheAliaseInDerselbenNotizErgebenKeineWarnung() {
        var resolver = new LinkResolver(List.of(note("NPCs/Varek der Graue.md", """
                ---
                aliases: [Der Graue, der graue]
                ---
                """)));

        assertThat(resolver.issues()).isEmpty();
    }

    @Test
    void leereAliaseWerdenIgnoriert() {
        // würden leere Aliase eingetragen, gäbe es hier einen Konflikt zwischen A und B
        var resolver = new LinkResolver(List.of(
                note("A.md", """
                        ---
                        aliases: [""]
                        ---
                        """),
                note("B.md", """
                        ---
                        aliases: ["  "]
                        ---
                        """)));

        assertThat(resolver.issues()).isEmpty();
    }

    private ParsedNote note(String path, String content) {
        return parser.parse(path, content);
    }
}
