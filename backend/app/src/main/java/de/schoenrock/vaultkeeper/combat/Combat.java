package de.schoenrock.vaultkeeper.combat;

import de.schoenrock.vaultkeeper.combat.CombatCommand.*;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public record Combat(List<Combatant> combatants, int round, UUID active, long version) {

    public static final Comparator<Combatant> ORDER = Comparator
            .comparingInt(Combatant::initiative).reversed()
            .thenComparing(Comparator.comparingInt(Combatant::initiativeBonus).reversed())
            .thenComparing(Combatant::name);

    public Combat {
        combatants = combatants.stream().sorted(ORDER).toList();
    }

    public static Combat empty() {
        return new Combat(List.of(), 0, null, 0);
    }

    Combat damage(UUID id, int amount) {
        if (amount < 0)
            throw new IllegalArgumentException("Schaden darf nicht negativ sein");

        Combatant target = find(id);
        return replace(target.withHp(Math.max(0, target.hp() - amount)));
    }

    private Combatant find(UUID id) {
        return combatants.stream()
                .filter(c -> c.id().equals(id))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unbekannter Kampfteilnehmer: " + id));
    }

    private int indexOf(UUID id) {
        for (int i = 0; i < combatants.size(); i++) {
            if (combatants.get(i).id().equals(id)) {
                return i;
            }
        }
        throw new IllegalArgumentException("Unbekannter Kampfteilnehmer: " + id);
    }

    private Combat replace(Combatant updated) {
        List<Combatant> list = combatants.stream()
                .map(c -> c.id().equals(updated.id()) ? updated : c)
                .toList();
        return new Combat(list, round, active, version);
    }


    Combat add(Combatant combatant) {
        List<Combatant> list = new ArrayList<>(combatants);
        list.add(combatant);
        return new Combat(list, round, active, version);
    }

    Combat add(AddCombatant command) {
        return add(new Combatant(UUID.randomUUID(), command.name(), command.side(), command.initiative(), command.initiativeBonus(), command.maxHp(), command.maxHp(), command.ac(), List.of(), command.hidden(), command.notePath()));
    }

    Combat remove(UUID id) {
        find(id);   // wirft bei unbekannter ID
        Combat base = id.equals(active) ? nextTurn() : this;
        List<Combatant> rest = base.combatants().stream()
                .filter(c -> !c.id().equals(id))
                .toList();
        if (rest.isEmpty()) {
            return empty();
        }
        return new Combat(rest, base.round(), base.active(), version);
    }


    Combat start() {
        if (combatants.isEmpty()) {
            throw new IllegalArgumentException("Ein Kampf ohne Teilnehmer kann nicht starten");
        }
        UUID active = combatants.getFirst().id();
        return new Combat(combatants, 1, active, version);
    }

    Combat nextTurn() {
        Combat ticked = tickConditions(active);
        return ticked.advance();
    }

    private Combat advance() {
        int start = indexOf(active);
        for (int step = 1; step <= combatants.size(); step++) {
            int i = (start + step) % combatants.size();
            boolean wrapped = start + step >= combatants.size();
            Combatant candidate = combatants.get(i);
            if (!candidate.isDefeated()) {
                return new Combat(combatants, wrapped ? round + 1 : round, candidate.id(), version);
            }
        }
        return this;   // niemand kann dran sein: Kampf bleibt, wie er ist
    }

    private Combat tickConditions(UUID id) {
        Combatant current = find(id);
        List<Condition> remaining = new ArrayList<>();
        for (Condition c : current.conditions()) {
            if (c.remainingRounds() == null) {
                remaining.add(c);
            } else if (c.remainingRounds() > 1) {
                remaining.add(new Condition(c.name(), c.remainingRounds() - 1));
            }
        }
        return replace(current.withConditions(remaining));
    }

    Combat addCondition(UUID id, String name, Integer rounds) {
        Combatant target = find(id);
        List<Condition> conditions = new ArrayList<>(target.conditions());
        conditions.add(new Condition(name, rounds));
        return replace(target.withConditions(conditions));
    }

    Combat removeCondition(UUID id, String name) {
        Combatant target = find(id);
        List<Condition> remaining = target.conditions().stream()
                .filter(c -> !c.name().equals(name))
                .toList();
        return replace(target.withConditions(remaining));
    }

    Combat heal(UUID id, int amount) {
        if (amount < 0)
            throw new IllegalArgumentException("Heilung darf nicht negativ sein");

        Combatant target = find(id);
        return replace(target.withHp(Math.min(target.maxHp(), target.hp() + amount)));
    }

    public Combat apply(CombatCommand command) {
        Combat next = switch (command) {
            case Start() -> start();
            case NextTurn() -> nextTurn();
            case AddCombatant add -> add(add);
            case RemoveCombatant(UUID id) -> remove(id);
            case Damage(UUID id, int amount) -> damage(id, amount);
            case Heal(UUID id, int amount) -> heal(id, amount);
            case AddCondition(UUID id, String name, Integer rounds) -> addCondition(id, name, rounds);
            case RemoveCondition(UUID id, String name) -> removeCondition(id, name);
            case SetHidden(UUID id, boolean hidden) -> setHidden(id, hidden);
            case End() -> empty();
        };
        return new Combat(next.combatants(), next.round(), next.active(), version + 1);
    }

    Combat withVersion(long version) {
        return new Combat(combatants, round, active, version);
    }


    Combat setHidden(UUID id, boolean hidden) {
        return replace(find(id).withHidden(hidden));
    }
}
