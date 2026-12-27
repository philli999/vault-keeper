package de.schoenrock.vaultkeeper.vault;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Set;

@Validated
@ConfigurationProperties(prefix = "vaultkeeper.vault")
public record VaultProperties(
        @NotBlank String path,
        // Kompendium, Vorlagen, Plugin-Daten, Übersichten nur für Obsidian und Aufgeräumtes
        @DefaultValue({"z_compendium", "z_Templates", "zz_System", "1-DM_Screen", "_archiv", "_to_delete"})
        Set<String> ignoredFolders,
        @DefaultValue("500ms") Duration debounce) {

    public Path vaultPath() {
        return Path.of(path);
    }
}