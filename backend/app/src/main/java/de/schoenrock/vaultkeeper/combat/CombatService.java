package de.schoenrock.vaultkeeper.combat;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

@Service
public class CombatService {

    private final CombatRepository repository;
    private final ApplicationEventPublisher publisher;
    private Combat combat;

    CombatService(CombatRepository repository, ApplicationEventPublisher publisher) {
        this.repository = repository;
        this.publisher = publisher;
        this.combat = repository.load().orElse(Combat.empty());
    }

    public synchronized Combat current() {
        return combat;
    }

    public synchronized Combat apply(CombatCommand command) {
        Combat next = combat.apply(command);
        repository.save(next);
        combat = next;
        publisher.publishEvent(new CombatChangedEvent(next));
        return next;
    }
}
