package de.schoenrock.vaultkeeper.combat;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;
import java.util.UUID;

public record PlayerView(int round, List<Entry> combatants, long version) {

    public enum HpStatus { UNVERLETZT, ANGESCHLAGEN, SCHWER_VERLETZT, KAMPFUNFAEHIG }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Entry(UUID id, String name, Side side, boolean active,
                        Integer hp, Integer maxHp, HpStatus status, List<Condition> conditions) {}

    public static PlayerView of(Combat combat) {
        List<Entry> entries = combat.combatants().stream()
                .filter(c -> !c.hidden())
                .map(c -> toEntry(c, combat.active()))
                .toList();
        return new PlayerView(combat.round(), entries, combat.version());
    }

    private static Entry toEntry(Combatant c, UUID active) {
        boolean party = c.side() == Side.PARTY;
        return new Entry(
                c.id(),
                c.name(),
                c.side(),
                c.id().equals(active),
                party ? c.hp() : null,
                party ? c.maxHp() : null,
                party ? null : status(c),
                c.conditions());
    }

    static HpStatus status(Combatant c) {
        if (c.hp() == 0) {
            return HpStatus.KAMPFUNFAEHIG;
        }
        if (c.hp() == c.maxHp()) {
            return HpStatus.UNVERLETZT;
        }
        return c.hp() * 2 > c.maxHp() ? HpStatus.ANGESCHLAGEN : HpStatus.SCHWER_VERLETZT;
    }
}
