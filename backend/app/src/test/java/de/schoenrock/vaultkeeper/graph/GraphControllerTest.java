package de.schoenrock.vaultkeeper.graph;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

@WebMvcTest(GraphController.class)
@WithMockUser(roles = "DM")
class GraphControllerTest {

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    GraphService service;

    @Test
    void liefertKnotenUndKanten() {
        given(service.graph()).willReturn(new GraphView(
                List.of(new GraphNode("NPCs/Elsa Brandt.md", "Elsa Brandt", "npc", 1),
                        new GraphNode("NPCs/Harbin Oster.md", "Harbin Oster", "npc", 1)),
                List.of(new GraphEdge("NPCs/Elsa Brandt.md", "NPCs/Harbin Oster.md"))));

        var json = assertThat(mvc.get().uri("/api/graph")).hasStatusOk().bodyJson();
        json.extractingPath("$.nodes[0].id").isEqualTo("NPCs/Elsa Brandt.md");
        json.extractingPath("$.nodes[0].degree").isEqualTo(1);
        json.extractingPath("$.edges[0].source").isEqualTo("NPCs/Elsa Brandt.md");
        json.extractingPath("$.edges[0].target").isEqualTo("NPCs/Harbin Oster.md");
    }
}
