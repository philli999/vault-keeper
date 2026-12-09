package de.schoenrock.vaultkeeper.vault;

import de.schoenrock.vaultkeeper.parser.VaultReader;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

class VaultWatcherTest {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    @TempDir
    Path vault;

    List<VaultChanges> batches = new CopyOnWriteArrayList<>();
    ChangeDebouncer debouncer = new ChangeDebouncer(Duration.ofMillis(50), batches::add);
    VaultWatcher watcher;

    @BeforeEach
    void setUp() throws IOException {
        Files.createDirectories(vault.resolve(".obsidian"));
        var properties = new VaultProperties(vault.toString(), Set.of(), Duration.ofMillis(50));
        watcher = new VaultWatcher(properties, new VaultReader(Set.of()), debouncer);
        watcher.start();
    }

    @AfterEach
    void tearDown() {
        watcher.stop();
        debouncer.shutdown();
    }

    @Test
    void meldetNeueNotiz() throws IOException {
        Files.writeString(vault.resolve("Neu.md"), "# Neu");

        await().atMost(TIMEOUT).until(() -> reportedNames().contains("Neu.md"));
    }

    @Test
    void meldetNotizInNeuemUnterordner() throws IOException {
        Path dir = Files.createDirectories(vault.resolve("Orte"));
        Files.writeString(dir.resolve("Dornbach.md"), "# Dornbach");

        await().atMost(TIMEOUT).until(() -> reportedNames().contains("Dornbach.md"));
    }

    @Test
    void ignoriertObsidianOrdnerUndAndereDateien() throws IOException {
        Files.writeString(vault.resolve(".obsidian/workspace.md"), "x");
        Files.writeString(vault.resolve("Bild.png"), "x");
        Files.writeString(vault.resolve("Notiz.md"), "# Notiz");

        await().atMost(TIMEOUT).until(() -> reportedNames().contains("Notiz.md"));
        assertThat(reportedNames()).containsOnly("Notiz.md");
    }

    @Test
    void geloeschterOrdnerLiestAllesNeu() throws IOException {
        Path dir = Files.createDirectories(vault.resolve("Orte"));
        await().pollDelay(Duration.ofMillis(300)).atMost(TIMEOUT).until(() -> true);

        Files.delete(dir);

        await().atMost(TIMEOUT).until(() -> batches.stream().anyMatch(VaultChanges::fullReload));
    }

    private List<String> reportedNames() {
        return batches.stream()
                .flatMap(b -> b.files().stream())
                .map(p -> p.getFileName().toString())
                .distinct()
                .toList();
    }
}