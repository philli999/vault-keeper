package de.schoenrock.vaultkeeper.combat;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.Deque;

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
    private static final int MAX_HISTORY = 20;
    private final Deque<Combat> history = new ArrayDeque<>();

    public synchronized Combat apply(CombatCommand command) {
        Combat next = combat.apply(command);
        repository.save(next);
        history.push(combat);
        if (history.size() > MAX_HISTORY) {
            history.removeLast();
        }
        combat = next;
        publisher.publishEvent(new CombatChangedEvent(next));
        return next;
    }

    public synchronized Combat undo() {
        Combat previous = history.poll();
        if (previous == null) {
            throw new IllegalArgumentException("Es gibt nichts rückgängig zu machen");
        }
        Combat restored = previous.withVersion(combat.version() + 1);
        repository.save(restored);
        combat = restored;
        publisher.publishEvent(new CombatChangedEvent(restored));
        return restored;
    }
}
