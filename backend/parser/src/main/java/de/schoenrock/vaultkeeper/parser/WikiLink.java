package de.schoenrock.vaultkeeper.parser;

public record WikiLink(
        String target,       // "Die Aschegilde"
        String heading,      // "Ziele" oder null
        String displayText,  // "Pläne" oder null
        String field) {      // "faction" bei Frontmatter-Links, null im Text
}
