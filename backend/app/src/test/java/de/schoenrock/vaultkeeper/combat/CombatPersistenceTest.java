package de.schoenrock.vaultkeeper.combat;

import de.schoenrock.vaultkeeper.TestcontainersConfiguration;
import de.schoenrock.vaultkeeper.combat.CombatCommand.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "vaultkeeper.vault.watch=false")
@Import(TestcontainersConfiguration.class)
class CombatPersistenceTest {

    @Autowired
    CombatService service;

    @Autowired
    CombatRepository repository;

    @BeforeEach
    void leererKampf() {
        service.apply(new End());
    }

    @Test
    void kampfUeberstehtEinenNeustart() {
        service.apply(new AddCombatant("Mira", Side.PARTY, 15, 2, 20, 16, false, null));
        service.apply(new AddCombatant("Goblin", Side.ENEMY, 12, 0, 7, 15, true, "Monster/Goblin.md"));
        Combat started = service.apply(new Start());
        UUID goblin = started.combatants().stream()
                .filter(c -> c.name().equals("Goblin")).findFirst().orElseThrow().id();
        service.apply(new Damage(goblin, 3));
        Combat before = service.apply(new AddCondition(goblin, "Vergiftet", 2));

        CombatService restarted = new CombatService(repository, event -> {});

        assertThat(restarted.current()).isEqualTo(before);
    }
}