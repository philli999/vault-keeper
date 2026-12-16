package de.schoenrock.vaultkeeper.graph;

import de.schoenrock.vaultkeeper.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "vaultkeeper.vault.watch=false")
@Import(TestcontainersConfiguration.class)
class GraphServiceTest {

    @Autowired
    GraphService service;

    GraphView graph;

    @BeforeEach
    void load() {
        graph = service.graph();
    }

    @Test
    void elsaVerweistAufHarbin() {
        assertThat(graph.edges()).contains(new GraphEdge("NPCs/Elsa Brandt.md", "NPCs/Harbin Oster.md"));
    }

    @Test
    void keineSelbstverweise() {
        assertThat(graph.edges()).noneMatch(e -> e.source().equals(e.target()));
    }

    @Test
    void keineKantenInsLeere() {
        Set<String> ids = graph.nodes().stream().map(GraphNode::id).collect(Collectors.toSet());
        assertThat(graph.edges()).allSatisfy(e -> assertThat(ids).contains(e.source(), e.target()));
    }

    @Test
    void keineDoppeltenKanten() {
        assertThat(graph.edges()).doesNotHaveDuplicates();
    }

    @Test
    void jedeNotizIstEinKnoten() {
        assertThat(graph.nodes()).hasSize(27);
    }

    @Test
    void dornbachHatHoeherenGradAlsEineNotizOhneVerweise() {
        assertThat(degreeOf("Sonstiges/Leer.md")).isZero();
        assertThat(degreeOf("Orte/Dornbach.md")).isGreaterThan(degreeOf("Sonstiges/Leer.md"));
    }

    private int degreeOf(String path) {
        return graph.nodes().stream()
                .filter(n -> n.id().equals(path))
                .findFirst().orElseThrow()
                .degree();
    }
}
