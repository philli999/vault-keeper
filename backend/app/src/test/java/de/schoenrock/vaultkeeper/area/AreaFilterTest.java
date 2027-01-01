package de.schoenrock.vaultkeeper.area;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AreaFilterTest {

    private static final Map<String, Object> MAGISCH = Map.of("category", "item", "rarity", "rare");
    private static final Map<String, Object> GEWOEHNLICH = Map.of("category", "item", "kind", "gear");

    @Test
    void allePasstImmer() {
        assertThat(new AreaFilter.All().matches(Map.of())).isTrue();
        assertThat(new AreaFilter.All().matches(MAGISCH)).isTrue();
    }

    @Test
    void hasFieldPasstNurMitWert() {
        AreaFilter filter = new AreaFilter.HasField("rarity");

        assertThat(filter.matches(MAGISCH)).isTrue();
        assertThat(filter.matches(GEWOEHNLICH)).isFalse();
    }

    @Test
    void leererTextUndLeereListeZaehlenAlsFehlend() {
        AreaFilter filter = new AreaFilter.HasField("rarity");

        assertThat(filter.matches(Map.of("rarity", ""))).isFalse();
        assertThat(filter.matches(Map.of("rarity", List.of()))).isFalse();
    }

    @Test
    void missingFieldIstDasGegenteil() {
        AreaFilter filter = new AreaFilter.MissingField("rarity");

        assertThat(filter.matches(GEWOEHNLICH)).isTrue();
        assertThat(filter.matches(MAGISCH)).isFalse();
        assertThat(filter.matches(Map.of("rarity", "  "))).isTrue();
    }

    @Test
    void fieldEqualsVergleichtDenWert() {
        AreaFilter filter = new AreaFilter.FieldEquals("kind", "condition");

        assertThat(filter.matches(Map.of("kind", "condition"))).isTrue();
        assertThat(filter.matches(Map.of("kind", "trap"))).isFalse();
        assertThat(filter.matches(Map.of())).isFalse();
    }
}
