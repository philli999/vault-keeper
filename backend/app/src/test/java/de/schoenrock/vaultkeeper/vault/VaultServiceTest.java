package de.schoenrock.vaultkeeper.vault;

import de.schoenrock.vaultkeeper.parser.VaultReader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VaultServiceTest {

    private VaultService serviceFor(Path path) {
        return new VaultService(
                new VaultReader(Set.of()),
                new VaultProperties(path.toString(), Set.of(), Duration.ZERO),
                event -> {});
    }

    @Test
    void currentThrowsBeforeLoad() {
        VaultService service = serviceFor(Path.of("egal"));

        assertThatThrownBy(service::current)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("noch nicht geladen");
    }

    @Test
    void loadFailsForMissingFolder(@TempDir Path dir) {
        Path missing = dir.resolve("gibt-es-nicht");
        VaultService service = serviceFor(missing);

        assertThatThrownBy(service::load)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Vault-Ordner nicht gefunden: " + missing);
    }

    @Test
    void loadReadsNotesFromFolder(@TempDir Path dir) throws IOException {
        Files.createDirectories(dir.resolve("Orte"));
        Files.writeString(dir.resolve("Orte/Mühlbach.md"), """
            ---
            category: location
            aliases: [Die Mühle]
            ---
            Ein kleines Dorf am Fluss. Hier wohnt [[Greta]].
            """);
        Files.writeString(dir.resolve("Greta.md"), """
            ---
            category: npc
            location: "[[Die Mühle]]"
            ---
            Müllerin in [[Orte/Mühlbach|Mühlbach]].
            """);

        VaultService service = serviceFor(dir);
        service.load();
        VaultSnapshot snapshot = service.current();

        assertThat(snapshot.notes()).hasSize(2);
        assertThat(snapshot.loadedAt()).isNotNull();
    }
}
