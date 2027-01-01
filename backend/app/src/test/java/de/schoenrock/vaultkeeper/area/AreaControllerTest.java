package de.schoenrock.vaultkeeper.area;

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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

@WebMvcTest(AreaController.class)
@WithMockUser(roles = "DM")
class AreaControllerTest {

    @Autowired
    MockMvcTester mvc;
    @MockitoBean
    AreaService service;

    @Test
    void liefertBereicheOhneFilter() {
        given(service.views()).willReturn(List.of(new AreaView("items-magic", AreaGroup.COMPENDIUM,
                "Magische Gegenstände", "diamond", "item",
                List.of(new Column("rarity", "Seltenheit", ColumnType.CODE, true)), 3)));

        var json = assertThat(mvc.get().uri("/api/areas")).hasStatusOk().bodyJson();
        json.extractingPath("$[0].key").isEqualTo("items-magic");
        json.extractingPath("$[0].columns[0].field").isEqualTo("rarity");
        json.extractingPath("$[0]").asMap().doesNotContainKey("filter");
    }

    @Test
    void liefertZeilenMitAufgeloestenLinks() {
        given(service.rows("npcs")).willReturn(List.of(new AreaRow("NPCs/Elsa Brandt.md", "Elsa Brandt",
                Map.of("status", "alive", "location", new LinkValue("Dornbach", "Orte/Dornbach.md")))));

        var json = assertThat(mvc.get().uri("/api/areas/npcs/rows")).hasStatusOk().bodyJson();
        json.extractingPath("$[0].path").isEqualTo("NPCs/Elsa Brandt.md");
        json.extractingPath("$[0].values.status").isEqualTo("alive");
        json.extractingPath("$[0].values.location.text").isEqualTo("Dornbach");
        json.extractingPath("$[0].values.location.path").isEqualTo("Orte/Dornbach.md");
    }

    @Test
    void unbekannterBereichGibt404() {
        given(service.rows("gibts-nicht")).willThrow(new AreaNotFoundException("gibts-nicht"));

        assertThat(mvc.get().uri("/api/areas/gibts-nicht/rows"))
                .hasStatus(HttpStatus.NOT_FOUND)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyJson()
                .extractingPath("$.key").isEqualTo("gibts-nicht");
    }
}
