package de.schoenrock.vaultkeeper.persistence;

import de.schoenrock.vaultkeeper.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class NoteRepositoryTest {

    @Autowired
    NoteRepository notes;

    @Autowired
    LinkRepository links;

    @Autowired
    TestEntityManager em;

    private NoteEntity note(String path, String title, String category) {
        return new NoteEntity(path, title, category, Map.of("category", category), "Text", Set.of());
    }

    private void link(NoteEntity source, String targetPath) {
        source.addLink(new LinkEntity(targetPath, null, null, null, targetPath));
    }

    /** Speichert, schreibt alles in die Datenbank und leert den Zwischenspeicher von Hibernate. */
    private void saveAndClear(NoteEntity... entities) {
        notes.saveAll(List.of(entities));
        em.flush();
        em.clear();
    }

    @Test
    void roundTripKeepsFrontmatterTagsAndLinks() {
        Map<String, Object> frontmatter = new LinkedHashMap<>();
        frontmatter.put("category", "npc");
        frontmatter.put("hp", 12);
        frontmatter.put("aliases", List.of("Die Müllerin", "Greta M."));
        NoteEntity greta = new NoteEntity("NPCs/Greta.md", "Greta", "npc", frontmatter,
                "Müllerin in [[Mühlbach]].", Set.of("händler", "fluss"));
        greta.addLink(new LinkEntity("Mühlbach", "Mühle", "das Dorf", "location", "Orte/Mühlbach.md"));

        saveAndClear(greta);
        NoteEntity loaded = notes.findById("NPCs/Greta.md").orElseThrow();

        assertThat(loaded).isNotSameAs(greta);
        assertThat(loaded.getTitle()).isEqualTo("Greta");
        assertThat(loaded.getCategory()).isEqualTo("npc");
        assertThat(loaded.getBody()).isEqualTo("Müllerin in [[Mühlbach]].");
        assertThat(loaded.getFrontmatter()).isEqualTo(frontmatter);
        assertThat(loaded.getTags()).containsExactlyInAnyOrder("händler", "fluss");
        assertThat(loaded.getLinks())
                .extracting(LinkEntity::getTarget, LinkEntity::getHeading, LinkEntity::getDisplayText,
                        LinkEntity::getField, LinkEntity::getTargetPath)
                .containsExactly(tuple("Mühlbach", "Mühle", "das Dorf", "location", "Orte/Mühlbach.md"));
        assertThat(loaded.getLinks())
                .allSatisfy(link -> assertThat(link.getSource().getPath()).isEqualTo("NPCs/Greta.md"));
    }

    @Test
    void findsByCategorySortedByTitle() {
        saveAndClear(
                note("NPCs/Zora.md", "Zora", "npc"),
                note("Orte/Dorf.md", "Dorf", "location"),
                note("NPCs/Anton.md", "Anton", "npc"));

        assertThat(notes.findByCategoryOrderByTitle("npc"))
                .extracting(NoteEntity::getTitle)
                .containsExactly("Anton", "Zora");
    }

    @Test
    void findsEachBacklinkSourceOnce() {
        NoteEntity dorf = note("Orte/Dorf.md", "Dorf", "location");
        NoteEntity anton = note("NPCs/Anton.md", "Anton", "npc");
        NoteEntity zora = note("NPCs/Zora.md", "Zora", "npc");
        link(anton, "Orte/Dorf.md");
        link(anton, "Orte/Dorf.md");
        link(zora, "Orte/Dorf.md");

        saveAndClear(dorf, anton, zora);

        assertThat(links.findBacklinkSources("Orte/Dorf.md"))
                .containsExactly("NPCs/Anton.md", "NPCs/Zora.md");
    }

    @Test
    void backlinksIgnoreSelfLinks() {
        // E9: Ein Verweis auf einen eigenen Abschnitt ist kein Backlink.
        NoteEntity dorf = note("Orte/Dorf.md", "Dorf", "location");
        NoteEntity anton = note("NPCs/Anton.md", "Anton", "npc");
        link(dorf, "Orte/Dorf.md");
        link(anton, "Orte/Dorf.md");

        saveAndClear(dorf, anton);

        assertThat(links.findBacklinkSources("Orte/Dorf.md")).containsExactly("NPCs/Anton.md");
    }

    @Test
    void noBacklinksForUnknownPath() {
        saveAndClear(note("Orte/Dorf.md", "Dorf", "location"));

        assertThat(links.findBacklinkSources("Gibt/Es/Nicht.md")).isEmpty();
    }

    private NoteEntity npc(String path, Map<String, Object> frontmatter) {
        return new NoteEntity(path, path, "npc", frontmatter, "Text", Set.of());
    }

    @Test
    void findsByFrontmatterField() {
        saveAndClear(
                npc("NPCs/Elsa.md", Map.of("category", "npc", "gender", "female")),
                npc("NPCs/Harbin.md", Map.of("category", "npc", "gender", "male")),
                npc("NPCs/Mira.md", Map.of("category", "npc", "gender", "female")),
                npc("NPCs/Ohne.md", Map.of("category", "npc")));

        assertThat(notes.findByFrontmatterField("gender", "female"))
                .extracting(NoteEntity::getPath)
                .containsExactlyInAnyOrder("NPCs/Elsa.md", "NPCs/Mira.md");
    }

    @Test
    void comparesNumbersAsText() {
        saveAndClear(
                npc("NPCs/Stark.md", Map.of("category", "npc", "hp", 12)),
                npc("NPCs/Schwach.md", Map.of("category", "npc", "hp", 4)));

        assertThat(notes.findByFrontmatterField("hp", "12"))
                .extracting(NoteEntity::getPath)
                .containsExactly("NPCs/Stark.md");
    }

    @Test
    void unknownFieldFindsNothing() {
        saveAndClear(npc("NPCs/Elsa.md", Map.of("category", "npc", "gender", "female")));

        assertThat(notes.findByFrontmatterField("gibt_es_nicht", "female")).isEmpty();
    }

    private NoteEntity noteWithBody(String path, String title, String body) {
        return new NoteEntity(path, title, "npc", Map.of("category", "npc"), body, Set.of());
    }

    @Test
    void searchFindsGermanWordForms() {
        saveAndClear(noteWithBody("NPCs/Greta.md", "Greta", "Die Müllerin wohnt an der alten Mühle."));

        assertThat(notes.search("Mühlen"))
                .extracting(NoteRepository.SearchHitView::getPath)
                .containsExactly("NPCs/Greta.md");
    }

    @Test
    void searchRanksTitleAboveBody() {
        saveAndClear(
                noteWithBody("NPCs/Jäger.md", "Jäger", "Der Jäger verfolgt einen Wolf."),
                noteWithBody("Monster/Wolf.md", "Wolf", "Ein Raubtier aus dem Aschewald."));

        assertThat(notes.search("Wolf"))
                .extracting(NoteRepository.SearchHitView::getPath)
                .containsExactly("Monster/Wolf.md", "NPCs/Jäger.md");
    }

    @Test
    void searchSupportsExclusion() {
        saveAndClear(
                noteWithBody("A.md", "A", "Ein Wolf im Wald."),
                noteWithBody("B.md", "B", "Ein Wolf und ein Goblin."));

        assertThat(notes.search("wolf -goblin"))
                .extracting(NoteRepository.SearchHitView::getPath)
                .containsExactly("A.md");
    }

    @Test
    void snippetMarksHitsWithGuillemets() {
        saveAndClear(noteWithBody("A.md", "A", "Im Norden lebt ein Wolf."));

        assertThat(notes.search("Wolf").getFirst().getSnippet()).contains("«Wolf»");
    }
}
