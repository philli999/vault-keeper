package de.schoenrock.vaultkeeper.api;

import de.schoenrock.vaultkeeper.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.util.Comparator;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class NoteQueryServiceTest {

    @Autowired
    NoteQueryService service;


    @Test
    void listsAllNotesWithoutFilter() {
        assertThat(service.list(null, null)).hasSize(27);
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
        assertThat(service.list(null, null))
                .extracting(NoteSummary::title)
                .isSortedAccordingTo(Comparator.naturalOrder());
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
    void searchFindsDornbachFirst() {
        assertThat(service.search("Dornbach"))
                .isNotEmpty()
                .first()
                .extracting(SearchHit::path)
                .isEqualTo("Orte/Dornbach.md");
    }

    @Test
    void rendersWikilinksInDemoVault() {
        String html = service.find("NPCs/Elsa Brandt.md").orElseThrow().html();

        assertThat(html)
                .contains("href=\"/notes/NPCs/Harbin%20Oster.md\"")
                .contains(">Harbin Oster</a>")
                .doesNotContain("[[");
    }
}