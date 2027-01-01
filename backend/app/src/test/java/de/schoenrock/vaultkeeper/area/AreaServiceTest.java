package de.schoenrock.vaultkeeper.area;

import de.schoenrock.vaultkeeper.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.util.Comparator;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Gegen den Demo-Vault, wie NoteQueryServiceTest. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class AreaServiceTest {

    @Autowired
    AreaService service;

    private AreaRow row(String key, String title) {
        return service.rows(key).stream()
                .filter(r -> r.title().equals(title))
                .findFirst()
                .orElseThrow();
    }

    @Test
    void npcsSindNachTitelSortiert() {
        assertThat(service.rows("npcs"))
                .extracting(AreaRow::title)
                .contains("Elsa Brandt", "Harbin Oster")
                .isSortedAccordingTo(Comparator.comparing((String title) -> title.replace(" ", "").toLowerCase()));
    }

    @Test
    void linkInDerFrontmatterHatTextUndPfad() {
        AreaRow elsa = row("npcs", "Elsa Brandt");

        assertThat(elsa.path()).isEqualTo("NPCs/Elsa Brandt.md");
        assertThat(elsa.values().get("location")).isEqualTo(new LinkValue("Dornbach", "Orte/Dornbach.md"));
        assertThat(elsa.values().get("faction")).isEqualTo(new LinkValue("Die Stadtwache", "Fraktionen/Die Stadtwache.md"));
    }

    @Test
    void werteSindNurDieSpaltenDesBereichs() {
        AreaRow elsa = row("npcs", "Elsa Brandt");

        assertThat(elsa.values())
                .containsEntry("status", "alive")
                .containsEntry("attitude", "neutral")
                .doesNotContainKeys("category", "gender", "aliases");
    }

    @Test
    void fehlendeFelderFehlenAuchInDenWerten() {
        assertThat(service.rows("npcs")).allSatisfy(r ->
                assertThat(r.values()).doesNotContainValue(null));
    }

    @Test
    void gegenstaendeOhneSeltenheitSindAusruestung() {
        assertThat(service.rows("items")).extracting(AreaRow::title).contains("Kalibrum", "Schlüssel zur Mine");
        assertThat(service.rows("items-magic")).extracting(AreaRow::title).doesNotContain("Kalibrum");
    }

    @Test
    void kampagnenEnthaltenDieDemoKampagne() {
        assertThat(service.rows("campaigns"))
                .singleElement()
                .satisfies(r -> {
                    assertThat(r.title()).isEqualTo("Die Asche von Dornbach");
                    assertThat(r.values()).containsEntry("status", "active");
                });
    }

    @Test
    void monsterHabenHerausforderungsgradUndTyp() {
        assertThat(row("monsters", "Goblin").values())
                .containsEntry("cr", "1/4")
                .containsEntry("type", "humanoid");
    }

    @Test
    void viewsZaehlenDieZeilen() {
        List<AreaView> views = service.views();

        assertThat(views).filteredOn(v -> v.key().equals("campaigns"))
                .singleElement()
                .extracting(AreaView::count)
                .isEqualTo(1L);
        assertThat(views).allSatisfy(v ->
                assertThat(v.count()).isEqualTo(service.rows(v.key()).size()));
    }

    @Test
    void unbekannterBereichWirftAreaNotFound() {
        assertThatThrownBy(() -> service.rows("gibts-nicht"))
                .isInstanceOf(AreaNotFoundException.class)
                .hasMessageContaining("gibts-nicht");
    }
}
