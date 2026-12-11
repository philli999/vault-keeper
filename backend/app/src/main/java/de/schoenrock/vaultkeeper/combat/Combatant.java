package de.schoenrock.vaultkeeper.combat;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record Combatant(
        UUID id,
        String name,
        Side side,
        int initiative,
        int initiativeBonus,
        int hp,
        int maxHp,
        Integer ac,
        List<Condition> conditions,
        boolean hidden,
        String notePath
) {

    public Combatant {
        Objects.requireNonNull(id);
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Name fehlt");
        }

        if (maxHp < 1 || hp < 0 || hp > maxHp) {
            throw new IllegalArgumentException("Ungültige Trefferpunkte: " + hp + "/" + maxHp);
        }
        conditions = List.copyOf(conditions);
    }

    public Combatant withHp(int hp) {
        return new Combatant(id, name, side, initiative, initiativeBonus, hp, maxHp, ac, conditions, hidden, notePath);
    }

    public boolean isDefeated() {
        return side == Side.ENEMY && hp == 0;
    }

    public Combatant withConditions(List<Condition> conditions) {
        return new Combatant(id, name, side, initiative, initiativeBonus, hp, maxHp, ac, conditions, hidden, notePath);
    }

    public Combatant withHidden(boolean hidden) {
        return new Combatant(id, name, side, initiative, initiativeBonus, hp, maxHp, ac,
                conditions, hidden, notePath);
    }


}
