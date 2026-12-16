package de.schoenrock.vaultkeeper.combat;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import java.util.UUID;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = CombatCommand.Start.class, name = "start"),
        @JsonSubTypes.Type(value = CombatCommand.NextTurn.class, name = "nextTurn"),
        @JsonSubTypes.Type(value = CombatCommand.AddCombatant.class, name = "add"),
        @JsonSubTypes.Type(value = CombatCommand.RemoveCombatant.class, name = "remove"),
        @JsonSubTypes.Type(value = CombatCommand.Damage.class, name = "damage"),
        @JsonSubTypes.Type(value = CombatCommand.Heal.class, name = "heal"),
        @JsonSubTypes.Type(value = CombatCommand.AddCondition.class, name = "addCondition"),
        @JsonSubTypes.Type(value = CombatCommand.RemoveCondition.class, name = "removeCondition"),
        @JsonSubTypes.Type(value = CombatCommand.SetHidden.class, name = "setHidden"),
        @JsonSubTypes.Type(value = CombatCommand.End.class, name = "end"),
})
public sealed interface CombatCommand {
    record Start() implements CombatCommand {
    }

    record NextTurn() implements CombatCommand {
    }

    record AddCombatant(String name, Side side, int initiative, int initiativeBonus,
                        int maxHp, Integer ac, boolean hidden, String notePath) implements CombatCommand {
    }

    record RemoveCombatant(UUID id) implements CombatCommand {
    }

    record Damage(UUID id, int amount) implements CombatCommand {
    }

    record Heal(UUID id, int amount) implements CombatCommand {
    }

    record AddCondition(UUID id, String name, Integer rounds) implements CombatCommand {
    }

    record RemoveCondition(UUID id, String name) implements CombatCommand {
    }

    record SetHidden(UUID id, boolean hidden) implements CombatCommand {
    }

    record End() implements CombatCommand {
    }
}
