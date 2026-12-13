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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

@WebMvcTest(SearchController.class)
@WithMockUser(roles = "DM")
class SearchControllerTest {

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    NoteQueryService notes;

    @Test
    void acceptsValidQuery() {
        given(notes.search("Mühle")).willReturn(List.of(
                new SearchHit("Orte/Mühle.md", "Mühle", "location", "Die alte «Mühle» am Fluss")));

        assertThat(mvc.get().uri("/api/search?q=Mühle"))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$[0].snippet").isEqualTo("Die alte «Mühle» am Fluss");

        then(notes).should().search("Mühle");
    }

    @Test
    void rejectsEmptyQuery() {
        assertThat(mvc.get().uri("/api/search?q="))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);

        then(notes).shouldHaveNoInteractions();
    }

    @Test
    void rejectsTooShortQuery() {
        assertThat(mvc.get().uri("/api/search?q=a"))
                .hasStatus(HttpStatus.BAD_REQUEST);

        then(notes).shouldHaveNoInteractions();
    }

    @Test
    void rejectsMissingQuery() {
        assertThat(mvc.get().uri("/api/search"))
                .hasStatus(HttpStatus.BAD_REQUEST);

        then(notes).shouldHaveNoInteractions();
    }

    @Test
    void rejectsTooLongQuery() {
        assertThat(mvc.get().uri("/api/search?q=" + "x".repeat(101)))
                .hasStatus(HttpStatus.BAD_REQUEST);

        then(notes).shouldHaveNoInteractions();
    }
}
