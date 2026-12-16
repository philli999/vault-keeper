package de.schoenrock.vaultkeeper.combat;

import de.schoenrock.vaultkeeper.combat.CombatCommand.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class CombatServiceTest {

    CombatRepository repository;
    List<Object> events;
    CombatService service;

    @BeforeEach
    void setUp() {
        repository = mock(CombatRepository.class);
        events = new ArrayList<>();
        service = new CombatService(repository, events::add);
    }

    @Test
    void rueckgaengigStelltDenVorigenKampfWiederHer() {
        service.apply(add("Mira"));
        service.apply(add("Goblin"));

        Combat restored = service.undo();

        assertThat(restored.combatants()).extracting(Combatant::name).containsExactly("Mira");
        assertThat(service.current()).isEqualTo(restored);
    }

    @Test
    void wiederhergestellterStandHatEineHoehereVersion() {
        service.apply(add("Mira"));
        Combat before = service.apply(add("Goblin"));

        Combat restored = service.undo();

        assertThat(restored.version()).isGreaterThan(before.version());
    }

    @Test
    void rueckgaengigWirdGespeichertUndVerteilt() {
        service.apply(add("Mira"));
        events.clear();

        Combat restored = service.undo();

        verify(repository, times(2)).save(any());
        assertThat(events).singleElement()
                .isEqualTo(new CombatChangedEvent(restored));
    }

    @Test
    void mehrmalsRueckgaengigGehtSchrittFuerSchrittZurueck() {
        service.apply(add("Mira"));
        service.apply(add("Goblin"));
        service.apply(add("Wolf"));

        service.undo();
        service.undo();
        Combat restored = service.undo();

        assertThat(restored.combatants()).isEmpty();
    }

    @Test
    void ohneGeschichteGibtEsNichtsRueckgaengigZuMachen() {
        assertThatThrownBy(() -> service.undo())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("rückgängig");
    }

    @Test
    void merktSichHoechstensZwanzigSchritte() {
        for (int i = 1; i <= 25; i++) {
            service.apply(add("Goblin " + i));
        }

        for (int i = 0; i < 20; i++) {
            service.undo();
        }

        assertThat(service.current().combatants()).hasSize(5);
        assertThatThrownBy(() -> service.undo()).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void einNeuerBefehlNachRueckgaengigGehtVonDortWeiter() {
        service.apply(add("Mira"));
        service.apply(add("Goblin"));
        service.undo();

        Combat next = service.apply(add("Wolf"));

        assertThat(next.combatants()).extracting(Combatant::name).containsExactlyInAnyOrder("Mira", "Wolf");
    }

    private static AddCombatant add(String name) {
        return new AddCombatant(name, Side.ENEMY, 10, 0, 7, 15, false, null);
    }
}