package de.schoenrock.vaultkeeper.vault;

import de.schoenrock.vaultkeeper.parser.BacklinkIndex;
import de.schoenrock.vaultkeeper.parser.LinkResolver;
import de.schoenrock.vaultkeeper.parser.ParsedNote;

import java.time.Instant;
import java.util.List;

public record VaultSnapshot(
        List<ParsedNote> notes,
        LinkResolver resolver,
        BacklinkIndex backlinks,
        Instant loadedAt) {

    public VaultSnapshot {
        notes = List.copyOf(notes);
    }
}