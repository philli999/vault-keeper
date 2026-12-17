package de.schoenrock.vaultkeeper.parser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class VaultReaderTest {

    @TempDir
    Path vault;

    private final VaultReader reader = new VaultReader(Set.of("z_compendium"));

    @Test
    void liestSortierteMarkdownDateienInUnterordnern() throws IOException {
        write("Orte/Dornbach.md", "# Dornbach");
        write("NPCs/Mira.md", "---\ncategory: npc\n---\n");

        var notes = reader.read(vault);

        assertThat(notes).extracting(ParsedNote::path)
                .containsExactly("NPCs/Mira.md", "Orte/Dornbach.md");
    }


    @Test
    void andereDateienWerdenUebersprungen() throws IOException {
        write("Bild.png", "");
        write("Test.txt", "Das ist ein Test");
        write("Notiz.md", "# Notiz");

        var notes = reader.read(vault);

        assertThat(notes).extracting(ParsedNote::path).containsExactly("Notiz.md");
    }

    @Test
    void ausgeschlosseneOrdnerWerdenUebersprungen() throws IOException {
        write(".obsidian/workspace.md", "");
        write("z_compendium/Bestiarium/Wolf.md","# Wolf");
        write("Notiz.md", "# Notiz");

        var notes = reader.read(vault);

        assertThat(notes).extracting(ParsedNote::path).containsExactly("Notiz.md");
    }

    @Test
    void versteckteOrdnerWerdenUebersprungen() throws IOException {
        write(".stversions/NPCs/Elsa Brandt~20261216-201500.md", "# Elsa");
        write(".trash/Alt.md", "# Alt");
        write(".stfolder/.keep.md", "");
        write("NPCs/Elsa Brandt.md", "# Elsa");

        var notes = reader.read(vault);

        assertThat(notes).extracting(ParsedNote::path).containsExactly("NPCs/Elsa Brandt.md");
    }

    @Test
    void versteckterOrdnerOberhalbDesVaultsZaehltNicht() throws IOException {
        Path versteckterVault = vault.resolve(".local/vault");
        Files.createDirectories(versteckterVault);

        assertThat(reader.isNote(versteckterVault, versteckterVault.resolve("Notiz.md"))).isTrue();
    }

    @Test
    void dateiMitKaputterKodierungErgibtFehler() throws IOException {
        Files.write(vault.resolve("Kaputt.md"), new byte[] {(byte) 0xFF, (byte) 0xFE, 0x41});
        write("Gut.md", "# Gut");

        var notes = reader.read(vault);

        assertThat(notes).extracting(ParsedNote::path).containsExactly("Gut.md", "Kaputt.md");
        assertThat(notes.get(1).issues())
                .extracting(ParseIssue::severity)
                .containsExactly(Severity.ERROR);
    }

    @Test
    void erkenntNotizenAnEndungUndOrdner() {
        assertThat(reader.isNote(vault, vault.resolve("Orte/Dornbach.md"))).isTrue();
        assertThat(reader.isNote(vault, vault.resolve("Bild.png"))).isFalse();
        assertThat(reader.isNote(vault, vault.resolve(".obsidian/workspace.json"))).isFalse();
        assertThat(reader.isNote(vault, vault.resolve(".obsidian/notiz.md"))).isFalse();
        assertThat(reader.isNote(vault, vault.resolve("z_compendium/Bestiarium/Wolf.md"))).isFalse();
        assertThat(reader.isNote(vault, vault.resolve(".stversions/NPCs/Elsa Brandt~1.md"))).isFalse();
    }

    @Test
    void erkenntAuchGeloeschteDateienAlsNotiz() throws IOException {
        Path file = write("Weg.md", "# Weg");
        Files.delete(file);

        assertThat(reader.isNote(vault, file)).isTrue();
    }

    @Test
    void wurzelordnerIstNichtIgnoriert() {
        assertThat(reader.isIgnored(vault, vault)).isFalse();
    }

    @Test
    void ordnerOberhalbDesVaultsZaehlenNicht() throws IOException {
        Path inIgnoriertemOrdner = vault.resolve("z_compendium/mein-vault");
        Files.createDirectories(inIgnoriertemOrdner);

        assertThat(reader.isNote(inIgnoriertemOrdner, inIgnoriertemOrdner.resolve("Notiz.md"))).isTrue();
    }

    @Test
    void relativerPfadBenutztImmerSchraegstriche() {
        assertThat(reader.relativePath(vault, vault.resolve("NPCs").resolve("Elsa Brandt.md")))
                .isEqualTo("NPCs/Elsa Brandt.md");
    }

    @Test
    void einzelneNotizGleichtDerAusDemGanzenVault() throws IOException {
        Path file = write("NPCs/Elsa.md", "---\ncategory: npc\nlocation: \"[[Dornbach]]\"\n---\nKennt [[Harbin]].");
        write("Orte/Dornbach.md", "# Dornbach");

        ParsedNote einzeln = reader.readNote(vault, file);
        ParsedNote ausDemVault = reader.read(vault).stream()
                .filter(n -> n.path().equals("NPCs/Elsa.md"))
                .findFirst().orElseThrow();

        assertThat(einzeln).isEqualTo(ausDemVault);
    }

    private Path write(String relativePath, String content) throws IOException {
        Path file = vault.resolve(relativePath);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
        return file;
    }

}

