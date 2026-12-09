package de.schoenrock.vaultkeeper.persistence;

import de.schoenrock.vaultkeeper.parser.ParsedNote;
import de.schoenrock.vaultkeeper.vault.VaultChangedEvent;
import de.schoenrock.vaultkeeper.vault.VaultLoadedEvent;
import de.schoenrock.vaultkeeper.vault.VaultSnapshot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class VaultSyncService {

    private final NoteRepository noteRepo;
    private final NoteEntityMapper mapper;
    private static final Logger log = LoggerFactory.getLogger(VaultSyncService.class);

    public VaultSyncService(NoteRepository noteRepo, NoteEntityMapper mapper) {
        this.noteRepo = noteRepo;
        this.mapper = mapper;
    }

    @EventListener
    @Transactional
    public void onVaultLoaded(VaultLoadedEvent event) {
        noteRepo.deleteAllInBatch();
        VaultSnapshot snapshot = event.snapshot();
        List<NoteEntity> entities = snapshot.notes().stream()
                .map(note -> mapper.toEntity(note, snapshot.resolver()))
                .toList();
        noteRepo.saveAll(entities);
        log.info("{} Notizen in die Datenbank geschrieben", entities.size());
    }

    @EventListener
    @Order(1)
    @Transactional
    public void onVaultChanged(VaultChangedEvent event) {
        Set<String> stale = new HashSet<>(event.upserted());
        stale.addAll(event.removed());
        noteRepo.deleteAllByIdInBatch(stale);

        VaultSnapshot snapshot = event.snapshot();
        List<NoteEntity> entities = event.upserted().stream()
                .map(path -> snapshot.find(path).orElseThrow())
                .map(note -> mapper.toEntity(note, snapshot.resolver()))
                .toList();
        noteRepo.saveAll(entities);
    }
}
