package de.schoenrock.vaultkeeper.vault;

import java.nio.file.Path;
import java.util.Set;

public record VaultChanges(Set<Path> files, boolean fullReload) {
    public VaultChanges {
        files = Set.copyOf(files);
    }
}
