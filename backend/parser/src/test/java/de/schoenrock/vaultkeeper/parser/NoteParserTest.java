package de.schoenrock.vaultkeeper.parser;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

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
            var note = parser.parse("Sonstiges/Drache.md", """
                    ---
                    category: drache
                    ---
                    """);

            assertThat(note.category()).isEqualTo("drache");
            assertThat(note.issues()).singleElement()
                    .extracting(ParseIssue::severity).isEqualTo(Severity.WARNING);
        }

        @ParameterizedTest
        @CsvSource({
                "campaign", "session", "pc", "adventure", "chapter", "section",
                "npc", "location", "faction", "deity",
                "monster", "item", "reward", "spell", "rule", "hazard", "class", "subclass"})
        void kenntAlleKategorienDerKonvention(String category) {
            var note = parser.parse("Test.md", "---\ncategory: " + category + "\n---\n");

            assertThat(note.category()).isEqualTo(category);
            assertThat(note.issues()).extracting(ParseIssue::message)   // Pflichtfelder prüft die Klasse Pflichtfelder
                    .noneMatch(message -> message.startsWith("Unbekannte Kategorie"));
        }

        @Test
        void ordnernotizBrauchtKeineKategorie() {
            var note = parser.parse("Items/Intangible Treasures/Boon/Boon.md", """
                    ---
                    tags: [index]
                    ---
                    """);

            assertThat(note.category()).isNull();
            assertThat(note.issues()).isEmpty();
        }

        @Test
        void ordnernotizMitKategorieIstEineNormaleNotiz() {
            var note = parser.parse("Kampagnen/Lückenfüller/Lückenfüller.md", """
                    ---
                    category: kampagne
                    ---
                    """);

            assertThat(note.issues()).singleElement()
                    .extracting(ParseIssue::message).asString().contains("kampagne");
        }

        @Test
        void notizImHauptordnerIstKeineOrdnernotiz() {
            var note = parser.parse("Welt.md", """
                    ---
                    tags: [index]
                    ---
                    """);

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

        @Test
        void liestDatumAlsIsoText() {
            var note = parser.parse("Sessions/Session 01.md", """
            ---
            category: session
            played_on: 2026-10-24
            ---
            # Session 01
            """);

            assertThat(note.frontmatter()).containsEntry("played_on", "2026-10-24");
        }

        @Test
        void liestDatumMitUhrzeitAlsIsoText() {
            var note = parser.parse("Sessions/Session 02.md", """
            ---
            played_on: 2026-10-24 19:30:00
            ---
            """);

            assertThat(note.frontmatter()).containsEntry("played_on", "2026-10-24T19:30:00Z");
        }

        @Test
        void wandeltDatenInListenUm() {
            var note = parser.parse("Sessions/Bogen.md", """
            ---
            dates:
              - 2026-10-24
              - 2026-11-07
            ---
            """);

            assertThat(note.frontmatter()).containsEntry("dates", List.of("2026-10-24", "2026-11-07"));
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

    @Nested
    class LinksInFrontmatter {

        @Test
        void einzelnerLinkBekommtSeinFeld() {
            var note = parser.parse("Test.md", """
                    ---
                    category: npc
                    faction: "[[Die Aschegilde]]"
                    ---
                    """);

            assertThat(note.links()).containsExactly(new WikiLink("Die Aschegilde", null, null, "faction"));
            assertThat(note.issues()).isEmpty();
        }

        @Test
        void listeErgibtEinenLinkProEintrag() {
            var note = parser.parse("Test.md", """
                    ---
                    category: session
                    npcs: ["[[Mira Eisenhand]]", "[[Der Graue]]"]
                    ---
                    """);

            assertThat(note.links()).containsExactly(
                    new WikiLink("Mira Eisenhand", null, null, "npcs"),
                    new WikiLink("Der Graue", null, null, "npcs"));
        }

        @Test
        void listeMitBindestrichenGehtGenauso() {
            var note = parser.parse("Test.md", """
                    ---
                    category: session
                    npcs:
                      - "[[Mira Eisenhand]]"
                      - '[[Der Graue]]'
                    ---
                    """);

            assertThat(note.links()).extracting(WikiLink::target)
                    .containsExactly("Mira Eisenhand", "Der Graue");
        }

        @Test
        void linkMitUeberschriftUndAnzeigetext() {
            var note = parser.parse("Test.md", """
                    ---
                    category: npc
                    location: "[[Dornbach#Geschichte|das Dorf]]"
                    ---
                    """);

            assertThat(note.links()).containsExactly(new WikiLink("Dornbach", "Geschichte", "das Dorf", "location"));
        }

        @Test
        void leerzeichenUmDenLinkStoerenNicht() {
            var note = parser.parse("Test.md", """
                    ---
                    category: npc
                    location: "  [[Dornbach]]  "
                    ---
                    """);

            assertThat(note.links()).containsExactly(new WikiLink("Dornbach", null, null, "location"));
        }

        @Test
        void textStattLinkGibtWarnung() {
            var note = parser.parse("NPCs/Dimly Eisenhand.md", """
                    ---
                    category: npc
                    location: Schmiede
                    ---
                    """);

            assertThat(note.links()).isEmpty();
            assertThat(note.issues()).singleElement().satisfies(issue -> {
                assertThat(issue.severity()).isEqualTo(Severity.WARNING);
                assertThat(issue.message()).contains("location", "Schmiede");
            });
        }

        @Test
        void linkOhneAnfuehrungszeichenGibtWarnung() {
            var note = parser.parse("Test.md", """
                    ---
                    category: npc
                    location: [[Dornbach]]
                    ---
                    """);

            assertThat(note.links()).isEmpty();
            assertThat(note.issues()).singleElement().satisfies(issue -> {
                assertThat(issue.severity()).isEqualTo(Severity.WARNING);
                assertThat(issue.message()).contains("Anführungszeichen");
            });
        }

        @Test
        void leereVerschachtelteListeStuerztNichtAb() {
            var note = parser.parse("Test.md", """
                    ---
                    category: npc
                    location: [[]]
                    ---
                    """);

            assertThat(note.links()).isEmpty();
            assertThat(note.issues()).extracting(ParseIssue::severity).containsExactly(Severity.WARNING);
        }

        @Test
        void einbettungImLinkFeldGibtWarnung() {
            var note = parser.parse("Test.md", """
                    ---
                    category: location
                    kind: village
                    parent: "![[Karte.png]]"
                    ---
                    """);

            assertThat(note.links()).isEmpty();
            assertThat(note.embeds()).isEmpty();
            assertThat(note.issues()).extracting(ParseIssue::severity).containsExactly(Severity.WARNING);
        }

        @Test
        void zahlImLinkFeldGibtWarnung() {
            var note = parser.parse("Test.md", """
                    ---
                    category: npc
                    location: 5
                    ---
                    """);

            assertThat(note.links()).isEmpty();
            assertThat(note.issues()).extracting(ParseIssue::severity).containsExactly(Severity.WARNING);
        }

        @Test
        void leeresLinkFeldWirdIgnoriert() {
            var note = parser.parse("Test.md", """
                    ---
                    category: npc
                    faction: null
                    location:
                    ---
                    """);

            assertThat(note.links()).isEmpty();
            assertThat(note.issues()).isEmpty();
        }

        @Test
        void linkInUnbekanntemFeldWirdIgnoriert() {
            var note = parser.parse("Test.md", """
                    ---
                    category: npc
                    rivale: "[[Varek der Graue]]"
                    ---
                    """);

            assertThat(note.links()).isEmpty();
            assertThat(note.issues()).isEmpty();
        }

        @Test
        void extendsIstTextUndKeinLink() {
            var note = parser.parse("NPCs/Taran Lamoth.md", """
                    ---
                    category: npc
                    extends: Goblin
                    ---
                    """);

            assertThat(note.links()).isEmpty();
            assertThat(note.issues()).isEmpty();
        }

        @Test
        void liestDieLinkFelderVonKampagnenUndAbenteuern() {
            var note = parser.parse("Module/Kapitel 1/1.03 Taverne.md", """
                    ---
                    category: section
                    campaign: "[[Lückenfüller]]"
                    adventure: "[[Descent into Avernus]]"
                    chapter: "[[Kapitel 1]]"
                    up: "[[Kapitel 1]]"
                    prev: "[[1.02 Tor]]"
                    next: "[[1.04 Verlies]]"
                    items: ["[[Kalibrum]]"]
                    rewards: ["[[Segen des Wahnsinns]]"]
                    ---
                    """);

            assertThat(note.links()).extracting(WikiLink::target, WikiLink::field).containsExactly(
                    tuple("Lückenfüller", "campaign"),
                    tuple("Descent into Avernus", "adventure"),
                    tuple("Kapitel 1", "chapter"),
                    tuple("Kapitel 1", "up"),
                    tuple("1.02 Tor", "prev"),
                    tuple("1.04 Verlies", "next"),
                    tuple("Kalibrum", "items"),
                    tuple("Segen des Wahnsinns", "rewards"));
            assertThat(note.issues()).isEmpty();
        }

        @Test
        void frontmatterLinksKommenZuerstInDateireihenfolge() {
            var note = parser.parse("NPCs/Varek der Graue.md", """
                    ---
                    category: npc
                    location: "[[Der Verlorene Turm]]"
                    faction: "[[Die Aschegilde]]"
                    ---
                    Ehemaliger Stadtmagier von [[Dornbach]] und Kopf der [[Die Aschegilde]].
                    """);

            assertThat(note.links())
                    .extracting(WikiLink::target, WikiLink::field)
                    .containsExactly(
                            tuple("Der Verlorene Turm", "location"),
                            tuple("Die Aschegilde", "faction"),
                            tuple("Dornbach", null),
                            tuple("Die Aschegilde", null));
        }
    }

    @Nested
    class Tags {

        @Test
        void listeInDerFrontmatter() {
            var note = parser.parse("Test.md", """
                    ---
                    category: npc
                    tags: [boss, akt-1]
                    ---
                    """);

            assertThat(note.tags()).containsExactly("boss", "akt-1");
            assertThat(note.issues()).isEmpty();
        }

        @Test
        void einzelnerTagAlsText() {
            var note = parser.parse("Test.md", """
                    ---
                    category: npc
                    tags: boss
                    ---
                    """);

            assertThat(note.tags()).containsExactly("boss");
        }

        @Test
        void listeMitBindestrichenUndUmlaut() {
            var note = parser.parse("Test.md", """
                    ---
                    category: npc
                    tags:
                      - händler
                    ---
                    """);

            assertThat(note.tags()).containsExactly("händler");
        }

        @Test
        void rauteInDerFrontmatterWirdEntfernt() {
            var note = parser.parse("NPCs/Harbin Oster.md", """
                    ---
                    category: npc
                    tags: ["#mysterium"]
                    ---
                    """);

            assertThat(note.tags()).containsExactly("mysterium");
        }

        @Test
        void tagMitLeerzeichenGibtWarnung() {
            var note = parser.parse("Test.md", """
                    ---
                    category: npc
                    tags: ["akt 1"]
                    ---
                    """);

            assertThat(note.tags()).isEmpty();
            assertThat(note.issues()).singleElement().satisfies(issue -> {
                assertThat(issue.severity()).isEqualTo(Severity.WARNING);
                assertThat(issue.message()).contains("akt 1");
            });
        }

        @Test
        void zahlAlsTagGibtWarnung() {
            var note = parser.parse("Test.md", """
                    ---
                    category: npc
                    tags: [2026]
                    ---
                    """);

            assertThat(note.tags()).isEmpty();
            assertThat(note.issues()).extracting(ParseIssue::severity).containsExactly(Severity.WARNING);
        }

        @Test
        void rauteOhneAnfuehrungszeichenIstEinYamlKommentar() {
            var note = parser.parse("Test.md", """
                    ---
                    category: npc
                    tags: #boss
                    ---
                    """);

            assertThat(note.tags()).isEmpty();
            assertThat(note.issues()).isEmpty();
        }

        @Test
        void tagImText() {
            var note = parser.parse("Test.md", "Mira erwähnt einen Fremden. #hinweis");

            assertThat(note.tags()).containsExactly("hinweis");
        }

        @Test
        void ueberschriftenSindKeineTags() {
            var note = parser.parse("Test.md", """
                    # Titel
                    ## Abschnitt
                    Text mit #echt
                    """);

            assertThat(note.tags()).containsExactly("echt");
        }

        @Test
        void reineZiffernSindKeineTags() {
            var note = parser.parse("Test.md", "Raum #1 und Raum #2b");

            assertThat(note.tags()).containsExactly("2b");
            assertThat(note.issues()).isEmpty();
        }

        @Test
        void umlauteImText() {
            var note = parser.parse("Test.md", "Der Schmied ist #händler");

            assertThat(note.tags()).containsExactly("händler");
        }

        @Test
        void rauteInLinksIstKeinTag() {
            var note = parser.parse("Test.md",
                    "[[Die Aschegilde|Team #rot]], [[Dornbach#Geschichte]] und [[#Abschnitt]]");

            assertThat(note.tags()).isEmpty();
        }

        @Test
        void tagsImCodeWerdenIgnoriert() {
            var note = parser.parse("Test.md", """
                    Text `#inline` und
                    ```
                    #imBlock
                    ```
                    """);

            assertThat(note.tags()).isEmpty();
        }

        @Test
        void kleinbuchstabenUndKeineDoppelten() {
            var note = parser.parse("Test.md", """
                    ---
                    category: npc
                    tags: [Boss]
                    ---
                    Wichtig: #boss und #BOSS
                    """);

            assertThat(note.tags()).containsExactly("boss");
        }

        @Test
        void frontmatterTagsKommenZuerst() {
            var note = parser.parse("Test.md", """
                    ---
                    category: npc
                    tags: [zweiter]
                    ---
                    Text #erster
                    """);

            assertThat(note.tags()).containsExactly("zweiter", "erster");
        }
    }

    @Nested
    class Pflichtfelder {

        @Test
        void sessionMitAllenPflichtfeldernHatKeineWarnung() {
            var note = parser.parse("Sessions/Session 01.md", """
                    ---
                    category: session
                    campaign: "[[Lückenfüller]]"
                    played_on: 2026-10-24
                    ---
                    """);

            assertThat(note.issues()).isEmpty();
        }

        @Test
        void fehlendesPflichtfeldNenntFeldUndKategorie() {
            var note = parser.parse("Sessions/Session 01.md", """
                    ---
                    category: session
                    played_on: 2026-10-24
                    ---
                    """);

            assertThat(note.issues()).singleElement().satisfies(issue -> {
                assertThat(issue.severity()).isEqualTo(Severity.WARNING);
                assertThat(issue.message()).contains("campaign", "session");
            });
        }

        @ParameterizedTest(name = "{0} braucht {1}")
        @CsvSource({
                "session,  campaign played_on",
                "pc,       campaign player",
                "chapter,  adventure",
                "section,  adventure chapter",
                "location, kind",
                "item,     kind",
                "reward,   kind",
                "spell,    level school"})
        void jedesFehlendeFeldGibtEineEigeneWarnung(String category, String fields) {
            var note = parser.parse("Test.md", "---\ncategory: " + category + "\n---\n");
            List<String> expected = List.of(fields.split(" "));

            assertThat(note.issues()).hasSameSizeAs(expected)
                    .allSatisfy(issue -> assertThat(issue.severity()).isEqualTo(Severity.WARNING));
            for (String field : expected) {
                assertThat(note.issues()).extracting(ParseIssue::message)
                        .anySatisfy(message -> assertThat(message).contains(field));
            }
        }

        @ParameterizedTest(name = "kind: {0} fehlt")
        @ValueSource(strings = {"", "\"\"", "\"   \"", "[]", "null"})
        void leereWerteZaehlenAlsFehlend(String value) {
            var note = parser.parse("Orte/Dornbach.md", "---\ncategory: location\nkind: " + value + "\n---\n");

            assertThat(note.issues()).singleElement()
                    .extracting(ParseIssue::message).asString().contains("kind");
        }

        @Test
        void nullIstEinGesetzterWert() {
            var note = parser.parse("2-Kompendium/Zauber/Feuerblitz.md", """
                    ---
                    category: spell
                    level: 0
                    school: evocation
                    ---
                    """);

            assertThat(note.issues()).isEmpty();
        }

        @Test
        void kategorienOhnePflichtfelderBleibenStill() {
            var note = parser.parse("NPCs/Greta.md", """
                    ---
                    category: npc
                    ---
                    """);

            assertThat(note.issues()).isEmpty();
        }

        @Test
        void unbekannteKategorieGibtKeineWarnungZuPflichtfeldern() {
            var note = parser.parse("Test.md", """
                    ---
                    category: drache
                    ---
                    """);

            assertThat(note.issues()).singleElement()
                    .extracting(ParseIssue::message).asString().contains("drache");
        }

        @Test
        void kaputtesYamlGibtNurDenFehler() {
            var note = parser.parse("Sessions/Session 01.md", """
                    ---
                    category: session
                    campaign: [[Lückenfüller]
                    ---
                    """);

            assertThat(note.issues()).extracting(ParseIssue::severity).containsExactly(Severity.ERROR);
        }

        @Test
        void ordnernotizBrauchtKeinePflichtfelder() {
            var note = parser.parse("Items/Items.md", """
                    ---
                    tags: [index]
                    ---
                    """);

            assertThat(note.issues()).isEmpty();
        }
    }
}
