package de.schoenrock.vaultkeeper.parser;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.assertj.core.api.InstanceOfAssertFactories.LIST;

class DemoVaultTest {

    private static final Path DEMO_VAULT = Path.of("../../demo-vault");

    private static List<ParsedNote> notes;

    private static LinkResolver resolver;

    @BeforeAll
    static void readVault() throws IOException {
        notes = new VaultReader(Set.of("z_compendium")).read(DEMO_VAULT);
        resolver = new LinkResolver(notes);
    }

    @Test
    void liestAlleNotizenAusserhalbDesKompendiums() {
        assertThat(notes).hasSize(34);
        assertThat(notes).extracting(ParsedNote::path)
                .noneMatch(path -> path.startsWith("z_compendium/"));
    }

    @Test
    void varekDerGraue() {
        var varek = note("NPCs/Varek der Graue.md");

        assertThat(varek.category()).isEqualTo("npc");
        assertThat(varek.links())
                .extracting(WikiLink::target, WikiLink::field)
                .containsExactly(
                        tuple("Die Aschegilde", "faction"),
                        tuple("Der Verlorene Turm", "location"),
                        tuple("Dornbach", null));
        assertThat(varek.tags()).containsExactly("boss", "akt-1");
        assertThat(varek.issues()).isEmpty();
    }

    @Test
    void session01(){
        var session = note("Sessions/Session 01.md");

        assertThat(session.category()).isEqualTo("session");
        assertThat(session.links()) .extracting(WikiLink::target, WikiLink::field)
                .containsExactly(
                        tuple("Die Asche von Dornbach", "campaign"),
                        tuple("Mira Eisenhand","npcs"),
                        tuple("Der Graue", "npcs"),           // so liefert es der Parser, aufgelöst wird in loestDiePfeileAusDenErwartungenAuf
                        tuple("Zum Rostigen Kessel", "locations"),
                        tuple("Dornbach",null));
        assertThat(session.tags()).containsExactly("hinweis");
        assertThat(session.issues()).isEmpty();
    }

    @Test
    void geruechte(){
        var geruechte = note("Sonstiges/Gerüchte.md");

        assertThat(geruechte.category()).isNull();
        assertThat(geruechte.links()) .extracting(WikiLink::target, WikiLink::field)
                .containsExactly(
                        tuple("Aschewald", null),
                        tuple("Zum Rostigen Kessel", null),
                        tuple("Varek der Graue", null));
        assertThat(geruechte.issues()).isEmpty();
    }

    @Test
    void kaputt(){
        var kaputt = note("Sonstiges/Kaputt.md");

        assertThat(kaputt.issues()).extracting(ParseIssue::severity, ParseIssue::message)
                .containsExactly(
                        tuple(Severity.ERROR,"YAML ungültig in Zeile 3"));
    }

    @Test
    void dieAscheVonDornbach() {
        var kampagne = note("Kampagnen/Die Asche von Dornbach/Die Asche von Dornbach.md");

        assertThat(kampagne.category()).isEqualTo("campaign");
        assertThat(kampagne.frontmatter()).containsEntry("status", "active");
        // cards ist kein Link-Feld: Die Links darin liest erst der CampaignService
        assertThat(kampagne.links()).extracting(WikiLink::target, WikiLink::field)
                .containsExactly(tuple("Die Alte Mine", "module"));
        assertThat(kampagne.frontmatter().get("cards")).asInstanceOf(LIST).hasSize(2);
        assertThat(kampagne.issues()).isEmpty();
    }

    @Test
    void kartenDerKampagneZeigenAufVorhandeneNotizen() {
        var kampagne = note("Kampagnen/Die Asche von Dornbach/Die Asche von Dornbach.md");
        List<?> cards = (List<?>) kampagne.frontmatter().get("cards");

        assertThat(cards).allSatisfy(card -> {
            String link = (String) ((Map<?, ?>) card).get("link");
            String target = link.substring(2, link.length() - 2);      // ohne [[ und ]]
            assertThat(resolver.resolve(kampagne.path(), new WikiLink(target, null, null, "cards")).targetPath())
                    .as("Ziel der Karte %s", link)
                    .isNotNull();
        });
    }

    @Test
    void kampagneWirdVonSessionsCharakterenUndKapitelVerlinkt() {
        var kampagne = new BacklinkIndex(notes, resolver).sources("Kampagnen/Die Asche von Dornbach/Die Asche von Dornbach.md");

        assertThat(kampagne).containsExactly(
                "Kampagnen/Die Asche von Dornbach/Charaktere/Brom.md",
                "Kampagnen/Die Asche von Dornbach/Charaktere/Lysa.md",
                "Kampagnen/Die Asche von Dornbach/Kapitel 2 - In der Mine (Asche).md",
                "Sessions/Session 01.md", "Sessions/Session 02.md", "Sessions/Session 03.md");
    }

    @Test
    void dieAlteMine() {
        var abenteuer = note("Abenteuer/Die Alte Mine/Die Alte Mine.md");

        assertThat(abenteuer.category()).isEqualTo("adventure");
        assertThat(abenteuer.frontmatter()).containsEntry("level_range", "1-3");
        assertThat(abenteuer.links()).isEmpty();
        assertThat(abenteuer.issues()).isEmpty();
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', textBlock = """
            Abenteuer/Die Alte Mine/Kapitel 1 - Ankunft.md     ; 1
            Abenteuer/Die Alte Mine/Kapitel 2 - In der Mine.md ; 2
            """)
    void kapitelDesAbenteuers(String path, int order) {
        var kapitel = note(path);

        assertThat(kapitel.category()).isEqualTo("chapter");
        assertThat(kapitel.frontmatter()).containsEntry("order", order);
        assertThat(kapitel.links()).extracting(WikiLink::target, WikiLink::field)
                .containsExactly(tuple("Die Alte Mine", "adventure"));
        assertThat(kapitel.issues()).isEmpty();
    }

    @Test
    void angepasstesKapitelDerKampagne() {
        var kopie = note("Kampagnen/Die Asche von Dornbach/Kapitel 2 - In der Mine (Asche).md");

        assertThat(kopie.category()).isEqualTo("chapter");
        assertThat(kopie.frontmatter()).containsEntry("order", 2);
        assertThat(kopie.links()).extracting(WikiLink::target, WikiLink::field)
                .containsExactly(
                        tuple("Die Alte Mine", "adventure"),
                        tuple("Kapitel 2 - In der Mine", "based_on"),
                        tuple("Die Asche von Dornbach", "campaign"));
        assertThat(kopie.issues()).isEmpty();
    }

    @Test
    void brom() {
        var brom = note("Kampagnen/Die Asche von Dornbach/Charaktere/Brom.md");

        assertThat(brom.category()).isEqualTo("pc");
        assertThat(brom.links()).extracting(WikiLink::target, WikiLink::field)
                .containsExactly(tuple("Die Asche von Dornbach", "campaign"));
        assertThat(brom.frontmatter())
                .containsEntry("player", "Anna")
                .containsEntry("class", "Kämpfer")
                .containsEntry("level", 3)
                .containsEntry("passive_perception", 13)
                .containsEntry("status", "active");
        assertThat(brom.issues()).isEmpty();
    }

    @Test
    void lysaSpieltNichtMehrMit() {
        var lysa = note("Kampagnen/Die Asche von Dornbach/Charaktere/Lysa.md");

        assertThat(lysa.category()).isEqualTo("pc");
        assertThat(lysa.frontmatter())
                .containsEntry("player", "Ben")
                .containsEntry("status", "retired");
        assertThat(lysa.issues()).isEmpty();
    }

    /**
     * Die Links zwischen Kampagne, Abenteuer und Kapiteln, auf die sich die Kampagnen-API verlässt.
     */
    @ParameterizedTest
    @CsvSource(delimiter = ';', textBlock = """
            Kampagnen/Die Asche von Dornbach/Die Asche von Dornbach.md              ; Die Alte Mine           ; Abenteuer/Die Alte Mine/Die Alte Mine.md
            Kampagnen/Die Asche von Dornbach/Kapitel 2 - In der Mine (Asche).md     ; Kapitel 2 - In der Mine ; Abenteuer/Die Alte Mine/Kapitel 2 - In der Mine.md
            Kampagnen/Die Asche von Dornbach/Kapitel 2 - In der Mine (Asche).md     ; Die Asche von Dornbach  ; Kampagnen/Die Asche von Dornbach/Die Asche von Dornbach.md
            Kampagnen/Die Asche von Dornbach/Charaktere/Brom.md                     ; Die Asche von Dornbach  ; Kampagnen/Die Asche von Dornbach/Die Asche von Dornbach.md
            Abenteuer/Die Alte Mine/Kapitel 1 - Ankunft.md ; Die Alte Mine     ; Abenteuer/Die Alte Mine/Die Alte Mine.md
            """)
    void loestDieLinksDerKampagneAuf(String source, String target, String expectedPath) {
        loestDiePfeileAusDenErwartungenAuf(source, target, expectedPath);
    }

    @Test
    void dimlyEisenhand() {
        var dimly = note("NPCs/Dimly Eisenhand.md");

        assertThat(dimly.category()).isEqualTo("npc");
        assertThat(dimly.links()).extracting(WikiLink::target, WikiLink::field)
                .containsExactly(tuple("Kalibrum", null), tuple("Aschewald", null));
        assertThat(dimly.tags()).containsExactly("händler");
        assertThat(dimly.issues()).singleElement().satisfies(issue -> {
            assertThat(issue.severity()).isEqualTo(Severity.WARNING);
            assertThat(issue.message()).contains("location", "Schmiede");
        });
    }

    @Test
    void elsaBrandt() {
        var elsa = note("NPCs/Elsa Brandt.md");

        assertThat(elsa.category()).isEqualTo("npc");
        assertThat(elsa.links()).extracting(WikiLink::target, WikiLink::field)
                .containsExactly(
                        tuple("Die Stadtwache", "faction"),
                        tuple("Dornbach", "location"),
                        tuple("Harbin Oster", null));
        assertThat(elsa.tags()).isEmpty();
        assertThat(elsa.issues()).isEmpty();
    }

    @Test
    void harbinOster() {
        var harbin = note("NPCs/Harbin Oster.md");

        assertThat(harbin.category()).isEqualTo("npc");
        assertThat(harbin.links()).containsExactly(
                new WikiLink("Schlüssel zur Mine", null, null, "items"),     // Besitz steht beim Besitzer (E22)
                new WikiLink("Haus des Dorfvorstehers", null, "Haus", null));
        assertThat(harbin.tags()).containsExactly("mysterium");
        assertThat(harbin.issues()).isEmpty();
    }

    @Test
    void miraEisenhand() {
        var mira = note("NPCs/Mira Eisenhand.md");

        assertThat(mira.links()).extracting(WikiLink::target, WikiLink::field)
                .containsExactly(
                        tuple("Zum Rostigen Kessel", "location"),
                        tuple("Zum Rostigen Kessel", null),
                        tuple("Die Aschegilde", null));
        assertThat(mira.tags()).containsExactly("informantin");
        assertThat(mira.issues()).isEmpty();
    }

    @Test
    void miraKuhnis() {
        var mira = note("NPCs/Mira Kuhnis.md");

        assertThat(mira.category()).isEqualTo("npc");
        assertThat(mira.links()).extracting(WikiLink::target, WikiLink::field)
                .containsExactly(
                        tuple("Der Verlorene Turm", "location"),
                        tuple("Varek der Graue", null),
                        tuple("Taran Lamoth", null),
                        tuple("Die Aschegilde", null));
        assertThat(mira.issues()).isEmpty();
    }

    @Test
    void taranLamoth() {
        var taran = note("NPCs/Taran Lamoth.md");

        assertThat(taran.links()).extracting(WikiLink::target, WikiLink::field)
                .containsExactly(
                        tuple("Die Aschegilde", "faction"),
                        tuple("Zum Rostigen Kessel", "location"),
                        tuple("Varek der Graue", null),
                        tuple("Der Verlorene Turm", null));
        assertThat(taran.frontmatter())
                .containsEntry("extends", "Goblin")                  // Text, kein Link (E25)
                .containsEntry("hp", 24);
        assertThat(taran.issues()).isEmpty();
    }

    @Test
    void aschewolf() {
        var wolf = note("Monster/Aschewolf.md");

        assertThat(wolf.category()).isEqualTo("monster");
        assertThat(wolf.links()).extracting(WikiLink::target)
                .containsExactly("Aschewald", "Wolf (XMM)");
        assertThat(wolf.tags()).containsExactly("eigenbau");
        assertThat(wolf.frontmatter()).containsEntry("type", "beast");
        assertThat(wolf.issues()).isEmpty();
    }

    @Test
    void goblin() {
        var goblin = note("Monster/Goblin.md");

        assertThat(goblin.category()).isEqualTo("monster");
        assertThat(goblin.links()).isEmpty();
        assertThat(goblin.tags()).isEmpty();
        assertThat(goblin.frontmatter())
                .containsEntry("statblock", true)
                .containsEntry("name", "Goblin")              // passt zum Dateinamen, also keine Warnung
                .containsEntry("ac", 15)
                .containsEntry("hp", 7)
                .containsEntry("cr", "1/4");
        assertThat(goblin.issues()).isEmpty();
    }

    @Test
    void alteMine() {
        var mine = note("Orte/Alte Mine.md");

        assertThat(mine.category()).isEqualTo("location");
        assertThat(mine.links()).extracting(WikiLink::target, WikiLink::field)
                .containsExactly(
                        tuple("Aschewald", "parent"),
                        tuple("Schlüssel zur Mine", null),
                        tuple("Die Aschegilde", null));
        assertThat(mine.embeds()).containsExactly("Dornbach.png");
        assertThat(mine.codeBlocks()).singleElement().satisfies(block -> {
            assertThat(block.language()).isEqualTo("encounter");
            assertThat(block.content()).contains("3: Goblin", "1: Aschewolf");
        });
        assertThat(mine.tags()).containsExactly("akt-1");
        assertThat(mine.issues()).isEmpty();
    }

    @Test
    void aschewald() {
        var wald = note("Orte/Aschewald.md");

        assertThat(wald.links()).extracting(WikiLink::target, WikiLink::displayText)
                .containsExactly(
                        tuple("dornbach", null),          // so liefert es der Parser, aufgelöst wird in loestDiePfeileAusDenErwartungenAuf
                        tuple("Kalibrum", null),
                        tuple("Alte Mine", "alten Mine"));
        assertThat(wald.codeBlocks()).extracting(CodeBlock::language).containsExactly("leaflet");
        assertThat(wald.tags()).containsExactly("gefährlich");
        assertThat(wald.issues()).isEmpty();
    }

    @Test
    void dornbach() {
        var dorf = note("Orte/Dornbach.md");

        assertThat(dorf.category()).isEqualTo("location");
        assertThat(dorf.links()).isEmpty();
        assertThat(dorf.tags()).isEmpty();          // "## Geschichte" ist eine Überschrift, kein Tag
        assertThat(dorf.issues()).isEmpty();
    }

    @Test
    void hausDesDorfvorstehers() {
        var haus = note("Orte/Haus des Dorfvorstehers.md");

        assertThat(haus.links()).extracting(WikiLink::target, WikiLink::field)
                .containsExactly(
                        tuple("Dornbach", "parent"),
                        tuple("Harbin Oster", null),
                        tuple("Schlüssel zur Mine", null));
        assertThat(haus.issues()).isEmpty();
    }

    @Test
    void zumRostigenKessel() {
        var kessel = note("Orte/Zum Rostigen Kessel.md");

        assertThat(kessel.links()).extracting(WikiLink::target, WikiLink::field)
                .containsExactly(
                        tuple("Dornbach", "parent"),
                        tuple("Dornbach", null),
                        tuple("Mira Eisenhand", null),
                        tuple("Taran Lamoth", null));
        assertThat(kessel.tags()).containsExactly("sicherer-ort");
        assertThat(kessel.issues()).isEmpty();
    }

    @Test
    void dieAschegilde() {
        var gilde = note("Fraktionen/Die Aschegilde.md");

        assertThat(gilde.category()).isEqualTo("faction");
        assertThat(gilde.links()).extracting(WikiLink::target, WikiLink::field)
                .containsExactly(
                        tuple("Varek der Graue", "leader"),
                        tuple("Der Verlorene Turm", "headquarters"),
                        tuple("Dornbach", null),
                        tuple("Alte Mine", null),
                        tuple("Varek der Graue", null),
                        tuple("Taran Lamoth", null));
        assertThat(gilde.tags()).containsExactly("akt-1");
        assertThat(gilde.issues()).isEmpty();
    }

    @Test
    void dieStadtwache() {
        var wache = note("Fraktionen/Die Stadtwache.md");

        assertThat(wache.links()).extracting(WikiLink::target, WikiLink::field)
                .containsExactly(
                        tuple("Elsa Brandt", "leader"),
                        tuple("Dornbach", "headquarters"),
                        tuple("Harbin Oster", null));
        assertThat(wache.issues()).isEmpty();
    }

    @Test
    void kalibrum() {
        var schwert = note("Gegenstände/Kalibrum.md");

        assertThat(schwert.category()).isEqualTo("item");
        assertThat(schwert.links()).extracting(WikiLink::target)
                .containsExactly("Aschewald", "Dimly Eisenhand");
        assertThat(schwert.tags()).containsExactly("artefakt", "legende");
        // bewusst ohne kind, damit der Demo-Vault eine Warnung zu Pflichtfeldern hat
        assertThat(schwert.issues()).singleElement().satisfies(issue -> {
            assertThat(issue.severity()).isEqualTo(Severity.WARNING);
            assertThat(issue.message()).contains("kind");
        });
    }

    @Test
    void schluesselZurMine() {
        var schluessel = note("Gegenstände/Schlüssel zur Mine.md");

        assertThat(schluessel.links())
                .extracting(WikiLink::target, WikiLink::heading, WikiLink::field)
                .containsExactly(
                        tuple("Alte Mine", null, null),
                        tuple("Haus des Dorfvorstehers", "Arbeitszimmer", null));
        assertThat(schluessel.tags()).containsExactly("hinweis");
        assertThat(schluessel.issues()).isEmpty();
    }

    @Test
    void session02() {
        var session = note("Sessions/Session 02.md");

        assertThat(session.links()).extracting(WikiLink::target, WikiLink::field)
                .containsExactly(
                        tuple("Die Asche von Dornbach", "campaign"),
                        tuple("Elsa Brandt", "npcs"),
                        tuple("Harbin Oster", "npcs"),
                        tuple("Dimly Eisenhand", "npcs"),
                        tuple("Haus des Dorfvorstehers", "locations"),
                        tuple("Dornbach", "locations"),
                        tuple("Hauptfrau Brandt", null),   // so liefert es der Parser, aufgelöst wird in loestDiePfeileAusDenErwartungenAuf
                        tuple("Harbin Oster", null),
                        tuple("Schlüssel zur Mine", null),
                        tuple("Kalibrum", null));
        assertThat(session.tags()).containsExactly("hinweis");
        assertThat(session.issues()).isEmpty();
    }

    @Test
    void session03() {
        var session = note("Sessions/Session 03.md");

        assertThat(session.links())
                .extracting(WikiLink::target, WikiLink::heading, WikiLink::field)
                .containsExactly(
                        tuple("Die Asche von Dornbach", null, "campaign"),
                        tuple("Taran Lamoth", null, "npcs"),
                        tuple("Mira Kuhnis", null, "npcs"),
                        tuple("Aschewald", null, "locations"),
                        tuple("Alte Mine", null, "locations"),
                        tuple("Taran Lamoth", null, null),
                        tuple("Aschewald", null, null),
                        tuple("Alte Mine", null, null),
                        tuple("Die Aschegilde", "Ziele", null),
                        tuple("Mira Kuhnis", null, null));
        assertThat(session.tags()).containsExactly("hinweis", "akt-1");
        assertThat(session.issues()).isEmpty();
    }

    @Test
    void geruechteHabenEinenMarkdownBlock() {
        var geruechte = note("Sonstiges/Gerüchte.md");

        assertThat(geruechte.codeBlocks()).singleElement().satisfies(block -> {
            assertThat(block.language()).isEqualTo("markdown");
            assertThat(block.content()).contains("[[Kein Link]]");
        });
    }

    @Test
    void goettinDerAsche() {
        var goettin = note("Sonstiges/Göttin der Asche.md");

        assertThat(goettin.category()).isEqualTo("deity");
        assertThat(goettin.links()).extracting(WikiLink::target).containsExactly("Die Aschegilde");
        assertThat(goettin.issues()).isEmpty();                         // deity gehört zur Konvention
    }

    @Test
    void leereNotiz() {
        var leer = note("Sonstiges/Leer.md");

        assertThat(leer.category()).isNull();
        assertThat(leer.body()).isEmpty();
        assertThat(leer.links()).isEmpty();
        assertThat(leer.tags()).isEmpty();
        assertThat(leer.issues()).isEmpty();
    }

    @Test
    void readmeUndErwartungenSindNotizenOhneKategorie() {
        assertThat(note("README.md").category()).isNull();
        assertThat(note("Erwartungen.md").category()).isNull();
        assertThat(note("README.md").issues()).isEmpty();
        assertThat(note("Erwartungen.md").issues()).isEmpty();
    }

    /**
     * Die Pfeile aus Erwartungen.md. Eine leere letzte Spalte heißt: unaufgelöst.
     */
    @ParameterizedTest
    @CsvSource(delimiter = ';', textBlock = """
            Sessions/Session 01.md   ; Der Graue          ; NPCs/Varek der Graue.md
            Sessions/Session 02.md   ; Hauptfrau Brandt   ; NPCs/Elsa Brandt.md
            Orte/Aschewald.md        ; dornbach           ; Orte/Dornbach.md
            NPCs/Varek der Graue.md  ; Der Verlorene Turm ;
            Monster/Aschewolf.md     ; Wolf (XMM)         ;
            """)
    void loestDiePfeileAusDenErwartungenAuf(String source, String target, String expectedPath) {
        WikiLink link = note(source).links().stream()
                .filter(l -> l.target().equals(target))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Link " + target + " nicht in " + source));

        assertThat(resolver.resolve(source, link).targetPath()).isEqualTo(expectedPath);
    }

    @Test
    void demoVaultHatKeineMehrfachVergebenenNamen() {
        assertThat(resolver.issues()).isEmpty();
    }

    @Test
    void backlinksVonDornbach() {
        var backlinks = new BacklinkIndex(notes, resolver);

        // Abgeglichen mit Obsidian, "Verknüpfte Erwähnungen" bei Dornbach
        assertThat(backlinks.sources("Orte/Dornbach.md")).containsExactly(
                "Fraktionen/Die Aschegilde.md",
                "Fraktionen/Die Stadtwache.md",
                "NPCs/Elsa Brandt.md",
                "NPCs/Varek der Graue.md",
                "Orte/Aschewald.md",                 // über [[dornbach]] in Kleinschreibung
                "Orte/Haus des Dorfvorstehers.md",
                "Orte/Zum Rostigen Kessel.md",
                "Sessions/Session 01.md",            // über [[Dornbach#Geschichte]]
                "Sessions/Session 02.md");

        // Obsidian zählt jede Erwähnung: der Kessel verweist per parent und im Text, also 10
        assertThat(backlinks.incoming("Orte/Dornbach.md")).hasSize(10);
    }

    private static ParsedNote note(String path) {
        return notes.stream()
                .filter(n -> n.path().equals(path))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Notiz nicht gefunden: " + path));
    }
}