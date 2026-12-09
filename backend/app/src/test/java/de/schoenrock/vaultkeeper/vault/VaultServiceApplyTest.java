package de.schoenrock.vaultkeeper.vault;

import de.schoenrock.vaultkeeper.parser.VaultReader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class VaultServiceApplyTest {

    @TempDir
    Path vault;

    List<Object> events = new ArrayList<>();
    VaultService service;
    Path elsa;

    @BeforeEach
    void setUp() throws IOException {
        elsa = vault.resolve("Elsa.md");
        Files.writeString(elsa, "Kennt [[Harbin]].");
        var properties = new VaultProperties(vault.toString(), Set.of(), Duration.ofMillis(500));
        service = new VaultService(new VaultReader(Set.of()), properties, events::add);
        service.load();
        events.clear();
    }

    @Test
    void geaenderteDateiWirdUebernommen() throws IOException {
        Files.writeString(elsa, "Kennt niemanden.");

        VaultChangedEvent event = apply(elsa);

        assertThat(event.upserted()).containsExactly("Elsa.md");
        assertThat(event.removed()).isEmpty();
        assertThat(service.current().find("Elsa.md").orElseThrow().body()).contains("niemanden");
    }

    @Test
    void unveraenderteDateiLoestKeinEreignisAus() {
        service.apply(new VaultChanges(Set.of(elsa), false));

        assertThat(events).isEmpty();
    }

    @Test
    void geloeschteDateiWirdEntfernt() throws IOException {
        Files.delete(elsa);

        VaultChangedEvent event = apply(elsa);

        assertThat(event.removed()).containsExactly("Elsa.md");
        assertThat(service.current().find("Elsa.md")).isEmpty();
    }

    @Test
    void neueNotizMachtBestehendenLinkBetroffen() throws IOException {
        Path harbin = vault.resolve("Harbin.md");
        Files.writeString(harbin, "# Harbin");

        VaultChangedEvent event = apply(harbin);

        assertThat(event.upserted()).containsExactlyInAnyOrder("Harbin.md", "Elsa.md");
    }

    @Test
    void ueberlaufLiestAllesNeu() {
        service.apply(new VaultChanges(Set.of(), true));

        assertThat(events).singleElement().isInstanceOf(VaultLoadedEvent.class);
    }

    private VaultChangedEvent apply(Path... files) {
        service.apply(new VaultChanges(Set.of(files), false));
        assertThat(events).singleElement().isInstanceOf(VaultChangedEvent.class);
        return (VaultChangedEvent) events.getFirst();
    }
}