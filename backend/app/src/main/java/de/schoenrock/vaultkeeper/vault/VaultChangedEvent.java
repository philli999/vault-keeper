package de.schoenrock.vaultkeeper.vault;

import java.util.Set;

public record VaultChangedEvent(VaultSnapshot snapshot, Set<String> upserted, Set<String> removed) {
    public VaultChangedEvent {
        upserted = Set.copyOf(upserted);
        removed = Set.copyOf(removed);
    }
}
