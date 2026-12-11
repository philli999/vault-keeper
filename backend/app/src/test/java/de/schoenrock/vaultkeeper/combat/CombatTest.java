package de.schoenrock.vaultkeeper.combat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CombatTest {

    // 1. Reihenfolge

    @Test
    void sortiertNachInitiativeDannBonusDannName() {
        Combat combat = combatOf(
                enemy("Goblin B", 12, 1),
                enemy("Goblin A", 12, 1),
                hero("Mira", 12, 3),
                enemy("Wolf", 15, 0));

        assertThat(combat.combatants()).extracting(Combatant::name)
                .containsExactly("Wolf", "Mira", "Goblin A", "Goblin B");
    }

    @Test
    void hinzufuegenWaehrendDesKampfesBehaeltDenAktiven() {
        Combat combat = combatOf(hero("Mira", 10, 0), enemy("Goblin", 5, 0)).start().nextTurn();
        UUID activeBefore = combat.active();

        Combat after = combat.add(enemy("Wolf", 20, 0));

        assertThat(after.active()).isEqualTo(activeBefore);
    }

    // 2. Start

    @Test
    void startSetztRundeEinsUndDenErstenAktiv() {
        Combat combat = combatOf(enemy("Goblin", 5, 0), hero("Mira", 10, 0)).start();

        assertThat(combat.round()).isEqualTo(1);
        assertThat(nameOfActive(combat)).isEqualTo("Mira");
    }

    @Test
    void startOhneTeilnehmerIstEinFehler() {
        assertThatThrownBy(() -> Combat.empty().start())
                .isInstanceOf(IllegalArgumentException.class);
    }

    // 3. Nächster Zug

    @Test
    void naechsterZugGehtWeiterUndBeginntNachDemLetztenEineNeueRunde() {
        Combat combat = combatOf(hero("Mira", 10, 0), enemy("Goblin", 5, 0)).start();

        combat = combat.nextTurn();
        assertThat(nameOfActive(combat)).isEqualTo("Goblin");
        assertThat(combat.round()).isEqualTo(1);

        combat = combat.nextTurn();
        assertThat(nameOfActive(combat)).isEqualTo("Mira");
        assertThat(combat.round()).isEqualTo(2);
    }

    @Test
    void besiegteGegnerWerdenUebersprungen() {
        Combat combat = combatOf(hero("Mira", 10, 0), enemy("Goblin", 5, 0), enemy("Wolf", 1, 0)).start();
        combat = combat.damage(idOf(combat, "Goblin"), 100);

        assertThat(nameOfActive(combat.nextTurn())).isEqualTo("Wolf");
    }

    @Test
    void gruppeBeiNullTpIstTrotzdemDran() {
        Combat combat = combatOf(enemy("Goblin", 10, 0), hero("Mira", 5, 0)).start();
        combat = combat.damage(idOf(combat, "Mira"), 100);

        assertThat(nameOfActive(combat.nextTurn())).isEqualTo("Mira");
    }

    @Test
    @Timeout(1)
    void endetNichtInEinerEndlosschleifeWennAlleGegnerBesiegtSind() {
        Combat combat = combatOf(enemy("Goblin", 10, 0), enemy("Wolf", 5, 0)).start();
        combat = combat.damage(idOf(combat, "Goblin"), 100).damage(idOf(combat, "Wolf"), 100);

        combat.nextTurn();
    }

    // 4. Zustände

    @Test
    void zustandLaeuftAmEndeDesEigenenZugesAb() {
        Combat combat = combatOf(hero("Mira", 10, 0), enemy("Goblin", 5, 0)).start();
        UUID mira = idOf(combat, "Mira");
        combat = combat.addCondition(mira, "Gesegnet", 2);

        combat = combat.nextTurn();   // Ende von Miras Zug: 2 → 1
        assertThat(conditionsOf(combat, "Mira")).containsExactly(new Condition("Gesegnet", 1));

        combat = combat.nextTurn();   // Ende vom Goblin-Zug: Mira bleibt bei 1
        assertThat(conditionsOf(combat, "Mira")).containsExactly(new Condition("Gesegnet", 1));

        combat = combat.nextTurn();   // Ende von Miras Zug: 1 → weg
        assertThat(conditionsOf(combat, "Mira")).isEmpty();
    }

    @Test
    void zustandOhneAblaufBleibt() {
        Combat combat = combatOf(hero("Mira", 10, 0), enemy("Goblin", 5, 0)).start();
        combat = combat.addCondition(idOf(combat, "Mira"), "Vergiftet", null);

        combat = combat.nextTurn().nextTurn().nextTurn();

        assertThat(conditionsOf(combat, "Mira")).containsExactly(new Condition("Vergiftet", null));
    }

    @Test
    void zustandLaesstSichEntfernen() {
        Combat combat = combatOf(hero("Mira", 10, 0));
        UUID mira = idOf(combat, "Mira");
        combat = combat.addCondition(mira, "Vergiftet", null).removeCondition(mira, "Vergiftet");

        assertThat(conditionsOf(combat, "Mira")).isEmpty();
    }

    // 5. Schaden und Heilung

    @Test
    void schadenSenktTpAberNichtUnterNull() {
        Combat combat = combatOf(enemy("Goblin", 5, 0));
        UUID goblin = idOf(combat, "Goblin");

        assertThat(hpOf(combat.damage(goblin, 3), "Goblin")).isEqualTo(4);
        assertThat(hpOf(combat.damage(goblin, 100), "Goblin")).isZero();
    }

    @Test
    void heilungHebtTpAberNichtUeberDasMaximum() {
        Combat combat = combatOf(hero("Mira", 10, 0));
        UUID mira = idOf(combat, "Mira");
        combat = combat.damage(mira, 10);

        assertThat(hpOf(combat.heal(mira, 4), "Mira")).isEqualTo(14);
        assertThat(hpOf(combat.heal(mira, 100), "Mira")).isEqualTo(20);
    }

    @Test
    void negativeWerteSindEinFehler() {
        Combat combat = combatOf(hero("Mira", 10, 0));
        UUID mira = idOf(combat, "Mira");

        assertThatThrownBy(() -> combat.damage(mira, -1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> combat.heal(mira, -1)).isInstanceOf(IllegalArgumentException.class);
    }

    // 6. Entfernen

    @Test
    void entfernenDesAktivenGibtDenZugWeiter() {
        Combat combat = combatOf(hero("Mira", 10, 0), enemy("Goblin", 5, 0)).start();

        Combat after = combat.remove(idOf(combat, "Mira"));

        assertThat(nameOfActive(after)).isEqualTo("Goblin");
        assertThat(after.combatants()).hasSize(1);
    }

    @Test
    void entfernenDesLetztenLeertDenKampf() {
        Combat combat = combatOf(hero("Mira", 10, 0)).start();

        Combat after = combat.remove(idOf(combat, "Mira"));

        assertThat(after.combatants()).isEmpty();
        assertThat(after.round()).isZero();
        assertThat(after.active()).isNull();
    }

    // 7. Unbekannte IDs

    @Test
    void unbekannteIdIstEinFehlerMitVerstaendlicherMeldung() {
        Combat combat = combatOf(hero("Mira", 10, 0));

        assertThatThrownBy(() -> combat.damage(UUID.randomUUID(), 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unbekannter Kampfteilnehmer");
    }

    // 8.2: Befehle

    @Test
    void jederBefehlErhoehtDieVersion() {
        Combat combat = Combat.empty()
                .apply(new CombatCommand.AddCombatant("Mira", Side.PARTY, 10, 0, 20, 16, false, null))
                .apply(new CombatCommand.Start());

        assertThat(combat.version()).isEqualTo(2);
    }

    @Test
    void neuerTeilnehmerStartetMitVollenTp() {
        Combat combat = Combat.empty()
                .apply(new CombatCommand.AddCombatant("Goblin", Side.ENEMY, 12, 2, 7, 15, true, "Monster/Goblin.md"));

        Combatant goblin = byName(combat, "Goblin");
        assertThat(goblin.hp()).isEqualTo(7);
        assertThat(goblin.hidden()).isTrue();
        assertThat(goblin.notePath()).isEqualTo("Monster/Goblin.md");
    }

    @Test
    void versteckenLaesstSichUmschalten() {
        Combat combat = combatOf(enemy("Goblin", 5, 0));
        UUID goblin = idOf(combat, "Goblin");

        combat = combat.apply(new CombatCommand.SetHidden(goblin, true));

        assertThat(byName(combat, "Goblin").hidden()).isTrue();
    }

    @Test
    void endeLeertDenKampfAberZaehltWeiter() {
        Combat combat = combatOf(hero("Mira", 10, 0)).start().apply(new CombatCommand.End());

        assertThat(combat.combatants()).isEmpty();
        assertThat(combat.version()).isEqualTo(1);
    }

    @Test
    void befehlWirdAusJsonGelesen() {
        UUID id = UUID.randomUUID();
        String json = "{\"type\":\"damage\",\"id\":\"" + id + "\",\"amount\":5}";

        CombatCommand command = JsonMapper.builder().build().readValue(json, CombatCommand.class);

        assertThat(command).isEqualTo(new CombatCommand.Damage(id, 5));
    }

    // Hilfsmethoden

    private static Combatant enemy(String name, int initiative, int bonus) {
        return new Combatant(UUID.randomUUID(), name, Side.ENEMY, initiative, bonus,
                7, 7, 15, List.of(), false, null);
    }

    private static Combatant hero(String name, int initiative, int bonus) {
        return new Combatant(UUID.randomUUID(), name, Side.PARTY, initiative, bonus,
                20, 20, 16, List.of(), false, null);
    }

    private static Combat combatOf(Combatant... combatants) {
        Combat combat = Combat.empty();
        for (Combatant c : combatants) {
            combat = combat.add(c);
        }
        return combat;
    }

    private static Combatant byName(Combat combat, String name) {
        return combat.combatants().stream().filter(c -> c.name().equals(name)).findFirst().orElseThrow();
    }

    private static UUID idOf(Combat combat, String name) {
        return byName(combat, name).id();
    }

    private static int hpOf(Combat combat, String name) {
        return byName(combat, name).hp();
    }

    private static List<Condition> conditionsOf(Combat combat, String name) {
        return byName(combat, name).conditions();
    }

    private static String nameOfActive(Combat combat) {
        return combat.combatants().stream()
                .filter(c -> c.id().equals(combat.active()))
                .findFirst().orElseThrow().name();
    }
}