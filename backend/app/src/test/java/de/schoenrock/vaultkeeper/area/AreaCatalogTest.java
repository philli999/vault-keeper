package de.schoenrock.vaultkeeper.area;

import de.schoenrock.vaultkeeper.parser.NoteParser;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AreaCatalogTest {

    private final AreaCatalog catalog = new AreaCatalog();

    @Test
    void schluesselSindEindeutig() {
        assertThat(catalog.all()).extracting(Area::key).doesNotHaveDuplicates();
    }

    @Test
    void schluesselSindKleinUndOhneLeerzeichen() {
        assertThat(catalog.all()).extracting(Area::key).allMatch(key -> key.matches("[a-z]+(-[a-z]+)*"));
    }

    @Test
    void jedeKategorieKenntDieKonvention() {
        // Ein Tippfehler wie "moster" ergäbe sonst nur eine leere Liste
        NoteParser parser = new NoteParser();
        assertThat(catalog.all()).allSatisfy(area ->
                assertThat(parser.parse("Test.md", "---\ncategory: " + area.category() + "\n---\n").issues())
                        .as("Kategorie %s von %s", area.category(), area.key())
                        .noneMatch(issue -> issue.message().startsWith("Unbekannte Kategorie")));
    }

    @Test
    void spaltenEinesBereichsSindEindeutig() {
        assertThat(catalog.all()).allSatisfy(area ->
                assertThat(area.columns()).extracting(Column::field).doesNotHaveDuplicates());
    }

    @Test
    void findetEinenBereichUeberDenSchluessel() {
        assertThat(catalog.find("items-magic")).hasValueSatisfying(area -> {
            assertThat(area.category()).isEqualTo("item");
            assertThat(area.filter()).isEqualTo(new AreaFilter.HasField("rarity"));
            assertThat(area.columns()).extracting(Column::field).contains("rarity");
        });
    }

    @Test
    void unbekannterSchluesselIstLeer() {
        assertThat(catalog.find("gibts-nicht")).isEmpty();
    }

    @Test
    void jedeGruppeHatMindestensEinenBereich() {
        assertThat(catalog.all()).extracting(Area::group).containsAll(java.util.List.of(AreaGroup.values()));
    }
}
