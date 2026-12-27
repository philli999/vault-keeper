package de.schoenrock.vaultkeeper.vault;

import de.schoenrock.vaultkeeper.parser.VaultReader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.Status;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class VaultHealthIndicatorTest {

    private VaultService serviceFor(Path path) {
        return new VaultService(
                new VaultReader(Set.of()),
                new VaultProperties(path.toString(), Set.of(), Duration.ZERO),
                event -> {});
    }

    @Test
    void downBeforeLoad(@TempDir Path dir) {
        VaultHealthIndicator indicator = new VaultHealthIndicator(serviceFor(dir));

        Health health = indicator.health();

        assert health != null;
        assertThat(health.getStatus()).isEqualTo(Status.DOWN);
        assertThat(health.getDetails()).containsKey("reason");
    }

    @Test
    void upWithCountsAfterLoad(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("Dorf.md"), """
                ---
                category: location
                kind: village
                ---
                Ein Dorf.
                """);
        VaultService service = serviceFor(dir);
        service.load();

        Health health = new VaultHealthIndicator(service).health();

        assert health != null;
        assertThat(health.getStatus()).isEqualTo(Status.UP);
        assertThat(health.getDetails())
                .containsEntry("notes", 1)
                .containsEntry("warnings", 0L)
                .containsEntry("errors", 0L)
                .containsEntry("loadedAt", service.current().loadedAt());
    }

    @Test
    void staysUpWhenNotesHaveErrors(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("Kaputt.md"), """
                ---
                category: [location
                ---
                YAML ist kaputt.
                """);
        VaultService service = serviceFor(dir);
        service.load();

        Health health = new VaultHealthIndicator(service).health();

        assert health != null;
        assertThat(health.getStatus()).isEqualTo(Status.UP);
        assertThat(health.getDetails()).containsEntry("errors", 1L);
    }
}
