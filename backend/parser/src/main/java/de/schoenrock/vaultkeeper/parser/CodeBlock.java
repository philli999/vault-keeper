package de.schoenrock.vaultkeeper.parser;

public record CodeBlock(
        String language,     // "encounter", "leaflet", "java" oder null
        String content) {    // Inhalt ohne die Zeilen mit den Backticks
}
