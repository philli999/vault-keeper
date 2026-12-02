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
    void dateiMitKaputterKodierungErgibtFehler() throws IOException {
        Files.write(vault.resolve("Kaputt.md"), new byte[] {(byte) 0xFF, (byte) 0xFE, 0x41});
        write("Gut.md", "# Gut");

        var notes = reader.read(vault);

        assertThat(notes).extracting(ParsedNote::path).containsExactly("Gut.md", "Kaputt.md");
        assertThat(notes.get(1).issues())
                .extracting(ParseIssue::severity)
                .containsExactly(Severity.ERROR);
    }

    private void write(String relativePath, String content) throws IOException {
        Path file = vault.resolve(relativePath);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }

}

