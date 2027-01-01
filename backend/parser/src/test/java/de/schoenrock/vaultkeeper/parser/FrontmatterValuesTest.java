package de.schoenrock.vaultkeeper.parser;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FrontmatterValuesTest {

    @Test
    void nullLeererTextUndLeereListeFehlen() {
        assertThat(FrontmatterValues.isMissing(null)).isTrue();
        assertThat(FrontmatterValues.isMissing("")).isTrue();
        assertThat(FrontmatterValues.isMissing("   ")).isTrue();
        assertThat(FrontmatterValues.isMissing(List.of())).isTrue();
    }

    @Test
    void nullUndFalseSindGesetzteWerte() {
        assertThat(FrontmatterValues.isMissing(0)).isFalse();
        assertThat(FrontmatterValues.isMissing(false)).isFalse();
        assertThat(FrontmatterValues.isMissing("rare")).isFalse();
        assertThat(FrontmatterValues.isMissing(List.of("forest"))).isFalse();
    }
}
