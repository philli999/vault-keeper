package de.schoenrock.vaultkeeper.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

@WebMvcTest(NoteController.class)
@WithMockUser(roles = "DM")
class NoteControllerTest {

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    NoteQueryService notes;

    @Test
    void listsNotesFilteredByCategory() {
        given(notes.list("npc", null)).willReturn(List.of(
                new NoteSummary("NPCs/Elsa Brandt.md", "Elsa Brandt", "npc", Set.of("wache"))));

        assertThat(mvc.get().uri("/api/notes?category=npc"))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$[0].title").isEqualTo("Elsa Brandt");
    }

    @Test
    void findsNoteByPathWithSlashAndSpace() {
        NoteDetail elsa = new NoteDetail(
                "NPCs/Elsa Brandt.md", "Elsa Brandt", "npc",
                Map.of("category", "npc"), Set.of(), "<p>Text</p>",
                List.of(), List.of(), List.of(), List.of(), List.of());
        given(notes.find("NPCs/Elsa Brandt.md")).willReturn(Optional.of(elsa));

        assertThat(mvc.get().uri("/api/notes/NPCs/Elsa Brandt.md"))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.path").isEqualTo("NPCs/Elsa Brandt.md");

        then(notes).should().find("NPCs/Elsa Brandt.md");
    }

    @Test
    void returnsNotFound() {
        given(notes.find("NPCs/Niemand.md")).willReturn(Optional.empty());

        assertThat(mvc.get().uri("/api/notes/NPCs/Niemand.md"))
                .hasStatus(HttpStatus.NOT_FOUND)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyJson()
                .extractingPath("$.path").isEqualTo("NPCs/Niemand.md");
    }

    @Test
    void listsAllNotesWithoutFilter() {
        given(notes.list(null, null)).willReturn(List.of(
                new NoteSummary("NPCs/Elsa Brandt.md", "Elsa Brandt", "npc", Set.of()),
                new NoteSummary("Orte/Dornbach.md", "Dornbach", "location", Set.of())));

        assertThat(mvc.get().uri("/api/notes"))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.length()").isEqualTo(2);

        then(notes).should().list(null, null);
    }

    @Test
    void listetAuchMehrAls50Notizen() {
        List<NoteSummary> viele = IntStream.range(0, 60)
                .mapToObj(i -> new NoteSummary("Notiz " + i + ".md", "Notiz " + i, null, Set.of()))
                .toList();
        given(notes.list(null, null)).willReturn(viele);

        assertThat(mvc.get().uri("/api/notes"))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.length()").isEqualTo(60);
    }
}
