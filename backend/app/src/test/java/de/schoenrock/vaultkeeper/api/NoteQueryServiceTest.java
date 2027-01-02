package de.schoenrock.vaultkeeper.api;

import de.schoenrock.vaultkeeper.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import de.schoenrock.vaultkeeper.parser.Severity;

import java.util.Comparator;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class NoteQueryServiceTest {

    @Autowired
    NoteQueryService service;


    @Test
    void listsAllNotesWithoutFilter() {
        assertThat(service.list(null, null)).hasSize(34);
    }

    @Test
    void listsOnlyNpcs() {
        assertThat(service.list("npc", null))
                .isNotEmpty()
                .allSatisfy(note -> assertThat(note.category()).isEqualTo("npc"))
                .extracting(NoteSummary::path)
                .contains("NPCs/Dimly Eisenhand.md");
    }

    @Test
    void filtersByTagWithUmlaut() {
        assertThat(service.list(null, "händler"))
                .extracting(NoteSummary::path)
                .containsExactly("NPCs/Dimly Eisenhand.md");
    }

    @Test
    void listIsSortedByTitle() {
        // Postgres sortiert nach der Collation der Datenbank, die Leerzeichen und Groß-/Kleinschreibung
        // im ersten Schritt übergeht: "Die Aschegilde" steht vor "Die Asche von Dornbach".
        // Javas naturalOrder() vergleicht dagegen Zeichencodes, dort käme das Leerzeichen zuerst.
        assertThat(service.list(null, null))
                .extracting(NoteSummary::title)
                .isSortedAccordingTo(Comparator.comparing(
                        (String title) -> title.replace(" ", "").toLowerCase(Locale.ROOT)));
    }

    @Test
    void listKeepsAllTagsWhenFilteringByOne() {
        // Der Filter-Join darf die Tags der Notiz nicht auf den gesuchten einschränken.
        NoteSummary dimly = service.list(null, "händler").getFirst();

        assertThat(dimly.tags()).contains("händler");
        assertThat(service.find("NPCs/Dimly Eisenhand.md").orElseThrow().tags())
                .isEqualTo(dimly.tags());
    }

    @Test
    void findsNoteWithLinksAndSortedBacklinks() {
        NoteDetail dornbach = service.find("Orte/Dornbach.md").orElseThrow();

        assertThat(dornbach.title()).isEqualTo("Dornbach");
        assertThat(dornbach.backlinks())
                .hasSize(9)
                .extracting(NoteRef::title)
                .isSortedAccordingTo(Comparator.naturalOrder());
        assertThat(dornbach.backlinks())
                .extracting(NoteRef::path)
                .doesNotContain("Orte/Dornbach.md");
    }

    @Test
    void findReturnsEmptyForUnknownPath() {
        assertThat(service.find("gibt/es/nicht.md")).isEmpty();
    }

    @Test
    void searchFindsBothNotesWithDornbachInTheTitleFirst() {
        // Beide haben "Dornbach" im Titel (Gewicht A) und damit fast denselben Rang.
        assertThat(service.search("Dornbach"))
                .extracting(SearchHit::path)
                .elements(0, 1)
                .containsExactlyInAnyOrder("Orte/Dornbach.md", "Kampagnen/Die Asche von Dornbach/Die Asche von Dornbach.md");
    }

    @Test
    void rendersWikilinksInDemoVault() {
        String html = service.find("NPCs/Elsa Brandt.md").orElseThrow().html();

        assertThat(html)
                .contains("href=\"/notes/NPCs/Harbin%20Oster\"")
                .contains(">Harbin Oster</a>")
                .doesNotContain("[[");
    }

    @Test
    void detailEnthaeltDieWarnungenDerNotiz() {
        NoteDetail kalibrum = service.find("Gegenstände/Kalibrum.md").orElseThrow();

        assertThat(kalibrum.issues())
                .singleElement()
                .satisfies(issue -> {
                    assertThat(issue.path()).isEqualTo("Gegenstände/Kalibrum.md");
                    assertThat(issue.title()).isEqualTo("Kalibrum");
                    assertThat(issue.severity()).isEqualTo(Severity.WARNING);
                    assertThat(issue.message()).contains("kind");
                });
    }

    @Test
    void detailOhneWarnungenHatLeereListe() {
        assertThat(service.find("Orte/Dornbach.md").orElseThrow().issues()).isEmpty();
    }

}
