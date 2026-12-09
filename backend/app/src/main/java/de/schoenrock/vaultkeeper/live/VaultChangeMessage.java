package de.schoenrock.vaultkeeper.live;

import java.util.Set;

public record VaultChangeMessage(Set<String> upserted, Set<String> removed, boolean full) {}

