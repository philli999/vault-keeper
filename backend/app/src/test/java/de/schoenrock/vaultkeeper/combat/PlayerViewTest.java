package de.schoenrock.vaultkeeper.combat;

import de.schoenrock.vaultkeeper.combat.PlayerView.Entry;
import de.schoenrock.vaultkeeper.combat.PlayerView.HpStatus;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PlayerViewTest {

    @Test
    void versteckteTeilnehmerFehlen() {
        Combat combat = combatOf(hero("Mira", 10, false), enemy("Goblin", 5, 7, 7, true));

        assertThat(PlayerView.of(combat).combatants()).extracting(Entry::name).containsExactly("Mira");
    }

    @Test
    void versteckterAktiverMarkiertNiemanden() {
        Combat combat = combatOf(enemy("Goblin", 20, 7, 7, true), hero("Mira", 10, false)).start();

        assertThat(PlayerView.of(combat).combatants()).noneMatch(Entry::active);
    }

    @Test
    void sichtbarerAktiverIstMarkiert() {
        Combat combat = combatOf(hero("Mira", 10, false), enemy("Goblin", 5, 7, 7, false)).start();

        assertThat(entry(combat, "Mira").active()).isTrue();
        assertThat(entry(combat, "Goblin").active()).isFalse();
    }

    @Test
    void gruppeSiehtZahlenUndKeinenStatus() {
        Entry mira = entry(combatOf(hero("Mira", 10, false)), "Mira");

        assertThat(mira.hp()).isEqualTo(20);
        assertThat(mira.maxHp()).isEqualTo(20);
        assertThat(mira.status()).isNull();
    }

    @Test
    void gegnerSehenStatusUndKeineZahlen() {
        Entry goblin = entry(combatOf(enemy("Goblin", 5, 7, 7, false)), "Goblin");

        assertThat(goblin.hp()).isNull();
        assertThat(goblin.maxHp()).isNull();
        assertThat(goblin.status()).isEqualTo(HpStatus.UNVERLETZT);
    }

    @Test
    void statusStufen() {
        assertThat(PlayerView.status(enemy("X", 1, 20, 20, false))).isEqualTo(HpStatus.UNVERLETZT);
        assertThat(PlayerView.status(enemy("X", 1, 11, 20, false))).isEqualTo(HpStatus.ANGESCHLAGEN);
        assertThat(PlayerView.status(enemy("X", 1, 10, 20, false))).isEqualTo(HpStatus.SCHWER_VERLETZT);
        assertThat(PlayerView.status(enemy("X", 1, 1, 20, false))).isEqualTo(HpStatus.SCHWER_VERLETZT);
        assertThat(PlayerView.status(enemy("X", 1, 0, 20, false))).isEqualTo(HpStatus.KAMPFUNFAEHIG);
    }

    @Test
    void zustaendeSiehtJeder() {
        Combat combat = combatOf(enemy("Goblin", 5, 7, 7, false));
        combat = combat.addCondition(combat.combatants().getFirst().id(), "Vergiftet", null);

        assertThat(entry(combat, "Goblin").conditions()).containsExactly(new Condition("Vergiftet", null));
    }

    private static Combatant hero(String name, int initiative, boolean hidden) {
        return new Combatant(UUID.randomUUID(), name, Side.PARTY, initiative, 0,
                20, 20, 16, List.of(), hidden, null);
    }

    private static Combatant enemy(String name, int initiative, int hp, int maxHp, boolean hidden) {
        return new Combatant(UUID.randomUUID(), name, Side.ENEMY, initiative, 0,
                hp, maxHp, 15, List.of(), hidden, null);
    }

    private static Combat combatOf(Combatant... combatants) {
        Combat combat = Combat.empty();
        for (Combatant c : combatants) {
            combat = combat.add(c);
        }
        return combat;
    }

    private static Entry entry(Combat combat, String name) {
        return PlayerView.of(combat).combatants().stream()
                .filter(e -> e.name().equals(name)).findFirst().orElseThrow();
    }
}