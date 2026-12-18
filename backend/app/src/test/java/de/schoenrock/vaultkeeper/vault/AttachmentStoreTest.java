package de.schoenrock.vaultkeeper.vault;

import de.schoenrock.vaultkeeper.parser.VaultReader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class AttachmentStoreTest {

    @TempDir
    Path vault;

    private AttachmentStore store;

    @BeforeEach
    void setUp() {
        store = new AttachmentStore(
                new VaultReader(Set.of("z_compendium")),
                new VaultProperties(vault.toString(), Set.of("z_compendium"), Duration.ZERO));
    }

    private Path write(String relative) throws IOException {
        Path file = vault.resolve(relative);
        Files.createDirectories(file.getParent());
        return Files.write(file, new byte[] {1, 2, 3});
    }

    @Test
    void findetBildInUnterordner() throws IOException {
        write("Orte/Karte.png");

        assertThat(store.find("Karte.png"))
                .hasValueSatisfying(p -> assertThat(p).endsWith(Path.of("Orte", "Karte.png")));
    }

    @Test
    void achtetNichtAufGrossUndKleinschreibung() throws IOException {
        write("Orte/Karte.png");

        assertThat(store.find("karte.PNG")).isPresent();
    }

    @Test
    void suchtNurNachDemDateinamen() throws IOException {
        write("Orte/Karte.png");

        assertThat(store.find("Bilder/Karte.png")).isPresent();
    }

    @Test
    void ignoriertVersteckteUndAusgeschlosseneOrdner() throws IOException {
        write(".obsidian/Symbol.png");
        write("z_compendium/Wolf.png");

        assertThat(store.find("Symbol.png")).isEmpty();
        assertThat(store.find("Wolf.png")).isEmpty();
    }

    @Test
    void liefertNurBilder() throws IOException {
        write("Orte/Dornbach.md");
        write("Regeln/Spielerhandbuch.pdf");

        assertThat(store.find("Dornbach.md")).isEmpty();
        assertThat(store.find("Spielerhandbuch.pdf")).isEmpty();
    }

    @Test
    void findetSpaeterAngelegteDatei() throws IOException {
        store.refresh();
        write("Orte/Neu.png");

        assertThat(store.find("Neu.png")).isPresent();
    }

    @Test
    void findetGeloeschteDateiNichtMehr() throws IOException {
        Path file = write("Orte/Karte.png");
        assertThat(store.find("Karte.png")).isPresent();

        Files.delete(file);

        assertThat(store.find("Karte.png")).isEmpty();
    }

    @Test
    void nimmtBeiDoppeltemNamenDenAlphabetischErstenPfad() throws IOException {
        write("B/Karte.png");
        write("A/Karte.png");

        assertThat(store.find("Karte.png"))
                .hasValueSatisfying(p -> assertThat(p).endsWith(Path.of("A", "Karte.png")));
    }
}
