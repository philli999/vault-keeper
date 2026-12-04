package de.schoenrock.vaultkeeper.persistence;

import de.schoenrock.vaultkeeper.TestcontainersConfiguration;
import de.schoenrock.vaultkeeper.vault.VaultService;
import de.schoenrock.vaultkeeper.vault.VaultSnapshot;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Prüft den ganzen Weg vom Vault bis in die Datenbank: Die Backlinks aus Postgres
 * müssen für jede Notiz mit denen aus dem Snapshot im Speicher übereinstimmen.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class VaultSyncIntegrationTest {

    @Autowired
    VaultService service;

    @Autowired
    NoteRepository notes;

    @Autowired
    LinkRepository links;

    @Test
    void databaseContainsAllNotes() {
        assertThat(notes.count()).isEqualTo(27);
    }

    @Test
    void dornbachHasNineBacklinks() {
        assertThat(links.findBacklinkSources("Orte/Dornbach.md")).hasSize(9);
    }

    @Test
    void backlinksInDatabaseMatchSnapshot() {
        VaultSnapshot snapshot = service.current();

        // Ohne Reihenfolge: Postgres sortiert Text nach Sprachregeln, Java nach Zeichencodes.
        assertThat(snapshot.notes()).allSatisfy(note ->
                assertThat(links.findBacklinkSources(note.path()))
                        .as("Backlinks von %s", note.path())
                        .containsExactlyInAnyOrderElementsOf(snapshot.backlinks().sources(note.path())));
    }

    @Test
    void findsFemaleNpcsInDemoVault() {
        assertThat(notes.findByFrontmatterField("gender", "female"))
                .extracting(NoteEntity::getPath)
                .containsExactlyInAnyOrder(
                        "NPCs/Elsa Brandt.md",
                        "NPCs/Mira Eisenhand.md",
                        "NPCs/Mira Kuhnis.md");
    }
}
