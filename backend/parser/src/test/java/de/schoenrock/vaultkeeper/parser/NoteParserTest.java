package de.schoenrock.vaultkeeper.parser;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class NoteParserTest {

    private final NoteParser parser = new NoteParser();


    @Nested
    class Frontmatter {


        @Test
        void liestKategorieUndTitel() {
            var note = parser.parse("NPCs/Mira.md", """
                    ---
                    category: npc
                    ---
                    # Mira
                    """);

            assertThat(note.category()).isEqualTo("npc");
            assertThat(note.title()).isEqualTo("Mira");
        }

        @Test
        void liestNotizenOhneFrontmatter() {
            var note = parser.parse("Sonstiges/Gerüchte.md", """
                    # Gerüchte
                    lorem ipsum
                    """);

            assertThat(note.category()).isNull();
            assertThat(note.body()).isEqualTo("# Gerüchte\nlorem ipsum");
            assertThat(note.issues()).isEmpty();
            assertThat(note.title()).isEqualTo("Gerüchte");
        }

        @Test
        void liestLeereDateien() {
            var note = parser.parse("Sonstiges/Leer.md", "");

            assertThat(note.title()).isEqualTo("Leer");
            assertThat(note.body()).isEmpty();
            assertThat(note.issues()).isEmpty();
        }

        @Test
        void meldetKaputtesYaml() {
            var note = parser.parse("Sonstiges/Kaputt.md", """
                    ---
                    category: npc
                    status: [alive
                    ---
                    Text bleibt erhalten.
                    """);

            assertThat(note.issues())
                    .extracting(ParseIssue::severity)
                    .containsExactly(Severity.ERROR);
            assertThat(note.frontmatter()).isEmpty();
            assertThat(note.category()).isNull();
            assertThat(note.body()).isEqualTo("Text bleibt erhalten.");
        }

        @Test
        void nenntDieZeileDesYamlFehlers() {
            var note = parser.parse("Sonstiges/Kaputt.md", """
                    ---
                    category: npc
                    status: [alive
                    ---
                    """);

            assertThat(note.issues()).singleElement()
                    .extracting(ParseIssue::message).asString()
                    .startsWith("YAML ungültig in Zeile");
        }

        @Test
        void uebernimmtAlleFelderInDieFrontmatter() {
            var note = parser.parse("NPCs/Varek der Graue.md", """
                    ---
                    category: npc
                    hp: 52
                    cr: "4"
                    tags: [boss, akt-1]
                    combat:
                      ac: 15
                    ---
                    # Varek
                    """);

            assertThat(note.frontmatter())
                    .containsEntry("category", "npc")
                    .containsEntry("hp", 52)
                    .containsEntry("cr", "4")
                    .containsEntry("tags", List.of("boss", "akt-1"))
                    .containsEntry("combat", Map.of("ac", 15));
            assertThat(note.issues()).isEmpty();
        }

        @Test
        void behaeltDieReihenfolgeDerFelder() {
            var note = parser.parse("Test.md", """
                    ---
                    category: npc
                    zebra: 1
                    alpha: 2
                    ---
                    """);

            assertThat(note.frontmatter().keySet()).containsExactly("category", "zebra", "alpha");
        }

        @Test
        void horizontaleLinieImTextGehoertZumText() {
            var note = parser.parse("Test.md", """
                    ---
                    category: npc
                    ---
                    Oben
                    ---
                    Unten
                    """);

            assertThat(note.category()).isEqualTo("npc");
            assertThat(note.body()).isEqualTo("Oben\n---\nUnten");
        }

        @Test
        void ohneSchliessendeZeileGibtEsKeineFrontmatter() {
            var note = parser.parse("Test.md", """
                    ---
                    category: npc
                    Text
                    """);

            assertThat(note.frontmatter()).isEmpty();
            assertThat(note.category()).isNull();
            assertThat(note.body()).isEqualTo("---\ncategory: npc\nText");
        }

        @Test
        void verstehtWindowsZeilenenden() {
            var note = parser.parse("Test.md", "---\r\ncategory: npc\r\n---\r\nText\r\n");

            assertThat(note.category()).isEqualTo("npc");
            assertThat(note.body()).isEqualTo("Text");
        }

        @Test
        void ignoriertBomAmDateianfang() {
            var note = parser.parse("Test.md", "\uFEFF---\ncategory: npc\n---\nText");

            assertThat(note.category()).isEqualTo("npc");
        }

        @Test
        void warntBeiUnbekannterKategorie() {
            var note = parser.parse("Sonstiges/Göttin der Asche.md", """
                    ---
                    category: deity
                    ---
                    """);

            assertThat(note.category()).isEqualTo("deity");
            assertThat(note.issues()).singleElement()
                    .extracting(ParseIssue::severity).isEqualTo(Severity.WARNING);
        }

        @Test
        void warntBeiFehlenderKategorieTrotzFrontmatter() {
            var note = parser.parse("Test.md", """
                    ---
                    tags: [test]
                    ---
                    """);

            assertThat(note.category()).isNull();
            assertThat(note.issues()).singleElement()
                    .extracting(ParseIssue::severity).isEqualTo(Severity.WARNING);
        }

        @Test
        void kategorieMussTextSein() {
            var note = parser.parse("Test.md", """
                    ---
                    category: 5
                    ---
                    """);

            assertThat(note.category()).isNull();
            assertThat(note.issues()).extracting(ParseIssue::severity).containsExactly(Severity.WARNING);
        }

        @Test
        void warntWennFrontmatterNurTextIst() {
            var note = parser.parse("Test.md", """
                    ---
                    nur ein Satz
                    ---
                    """);

            assertThat(note.frontmatter()).isEmpty();
            assertThat(note.issues()).extracting(ParseIssue::severity)
                    .containsExactly(Severity.WARNING, Severity.WARNING);
        }
    }

    @Nested
    class LinksImText {

        @ParameterizedTest
        @CsvSource(delimiter = ';', textBlock = """
                [[Dornbach]]                   ; Dornbach            ;            ;
                [[Zum Rostigen Kessel|Kessel]] ; Zum Rostigen Kessel ;            ; Kessel
                [[Dornbach#Geschichte]]        ; Dornbach            ; Geschichte ;
                [[Die Aschegilde#Ziele|Pläne]] ; Die Aschegilde      ; Ziele      ; Pläne
                [[ Dornbach ]]                 ; Dornbach            ;            ;
                """)
        void erkenntLinkVarianten(String markdown, String target, String heading, String display) {
            var note = parser.parse("Test.md", markdown);

            assertThat(note.links()).containsExactly(new WikiLink(target, heading, display, null));
        }

        @Test
        void erkenntEmbeds() {
            var note = parser.parse("Test.md", "![[Map]]");

            assertThat(note.links()).isEmpty();
            assertThat(note.embeds()).containsExactly("Map");
        }

        @Test
        void erkenntDoppelteLinksUndSpeichertEinen() {
            var note = parser.parse("Test.md", "[[Dornbach]] und nochmal [[Dornbach|das Dorf]]");

            assertThat(note.links())
                    .containsExactly(new WikiLink("Dornbach", null, null, null));
        }
    }

    @Nested
    class Codeblocks {

        @Test
        void ignoriertLinksInCodebloecken() {
            var note = parser.parse("Test.md", """
            Vorher [[Dornbach]]
            ```markdown
            [[Kein Link]]
            ```
            Nachher [[Aschewald]]
            """);

            assertThat(note.links())
                    .extracting(WikiLink::target)
                    .containsExactly("Dornbach", "Aschewald");
            assertThat(note.codeBlocks())
                    .containsExactly(new CodeBlock("markdown", "[[Kein Link]]"));
        }

        @Test
        void ignoriertLinksInTildeBloecken(){
            var note = parser.parse("Test.md", """
            Vorher [[Dornbach]]
            ~~~markdown
            [[Kein Link]]
            ~~~
            Nachher [[Aschewald]]
            """);

            assertThat(note.links())
                    .extracting(WikiLink::target)
                    .containsExactly("Dornbach", "Aschewald");
            assertThat(note.codeBlocks())
                    .containsExactly(new CodeBlock("markdown", "[[Kein Link]]"));
        }

        @Test
        void offenerBlockReichtBisZumEnde(){
            var note = parser.parse("Test.md", """
            ```markdown
            [[Kein Link]]
            Dies ist ein Test
            
            """);

            assertThat(note.codeBlocks()).containsExactly(new CodeBlock("markdown", "[[Kein Link]]\nDies ist ein Test"));
        }

        @Test
        void codeOhneLanguageWirdGespeichert(){
            var note = parser.parse("Test.md", """
                    ```
                    Dies ist ein Test
                    ```
                    """);

            assertThat(note.codeBlocks()).containsExactly(new CodeBlock(null, "Dies ist ein Test"));
        }

        @Test
        void bodyBehaeltDenCode() {
            var note = parser.parse("Test.md", """
            Text
            ```
            Code
            ```
        """);

            assertThat(note.body()).contains("Code");

        }

        @Test
        void ignoriertLinksInInlineCode() {
            var note = parser.parse("Test.md", "Schreib `[[Kein Link]]` oder [[Dornbach]]");

            assertThat(note.links())
                    .extracting(WikiLink::target)
                    .containsExactly("Dornbach");
        }
    }
}
