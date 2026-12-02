package de.schoenrock.vaultkeeper.parser;

public record ResolvedLink(String sourcePath, WikiLink link, String targetPath) {

    public boolean isResolved() {
        return targetPath != null;
    }
}
