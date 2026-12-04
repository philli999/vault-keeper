package de.schoenrock.vaultkeeper.persistence;

import de.schoenrock.vaultkeeper.TestcontainersConfiguration;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Macht das N+1-Problem sichtbar: Hibernate zählt jede Abfrage, die es an die Datenbank schickt.
 * Die Statistik ist nur in dieser Testklasse eingeschaltet, sie kostet sonst unnötig Zeit.
 */
@DataJpaTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@Import(TestcontainersConfiguration.class)
class NPlusOneTest {

    private static final int NOTES = 5;

    @Autowired
    NoteRepository notes;

    @Autowired
    TestEntityManager em;

    private Statistics statistics;

    @BeforeEach
    void saveNotesWithOneLinkEach() {
        for (int i = 1; i <= NOTES; i++) {
            NoteEntity note = new NoteEntity("Note" + i + ".md", "Note " + i, "npc",
                    Map.of("category", "npc"), "Text", Set.of());
            note.addLink(new LinkEntity("Ziel", null, null, null, null));
            notes.save(note);
        }
        em.flush();
        em.clear();

        statistics = em.getEntityManager().getEntityManagerFactory()
                .unwrap(SessionFactory.class).getStatistics();
        statistics.clear();
    }

    @Test
    void findAllLoadsLinksOneQueryPerNote() {
        List<NoteEntity> loaded = notes.findAll();
        int links = loaded.stream().mapToInt(note -> note.getLinks().size()).sum();

        assertThat(links).isEqualTo(NOTES);
        // 1 Abfrage für die Notizen + 1 je Notiz für ihre Links
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1 + NOTES);
    }

    @Test
    void findAllWithLinksNeedsOneQuery() {
        List<NoteEntity> loaded = notes.findAllWithLinks();
        int links = loaded.stream().mapToInt(note -> note.getLinks().size()).sum();

        assertThat(links).isEqualTo(NOTES);
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
    }
}
