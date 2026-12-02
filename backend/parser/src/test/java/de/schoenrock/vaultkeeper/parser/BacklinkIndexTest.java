package de.schoenrock.vaultkeeper.parser;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

class BacklinkIndexTest {

    private final NoteParser parser = new NoteParser();

    @Test
    void verweisErgibtBacklinkBeimZiel() {
        var index = index(
                note("A.md", "Siehe [[B]]"),
                note("B.md", "# B"));

        assertThat(index.sources("B.md")).containsExactly("A.md");
        assertThat(index.sources("A.md")).isEmpty();
    }

    @Test
    void frontmatterUndTextAufDasselbeZiel() {
        var index = index(
                note("Orte/Kessel.md", """
                        ---
                        parent: "[[Dornbach]]"
                        ---
                        Liegt mitten in [[Dornbach]].
                        """),
                note("Orte/Dornbach.md", "# Dornbach"));

        assertThat(index.incoming("Orte/Dornbach.md"))
                .extracting(ResolvedLink::sourcePath, l -> l.link().field())
                .containsExactly(
                        tuple("Orte/Kessel.md", "parent"),
                        tuple("Orte/Kessel.md", null));
        assertThat(index.sources("Orte/Dornbach.md")).containsExactly("Orte/Kessel.md");
    }

    @Test
    void unaufgeloesterLinkErzeugtKeinenBacklink() {
        var index = index(
                note("A.md", "Siehe [[Gibt es nicht]]"),
                note("B.md", "# B"));

        assertThat(index.incoming("A.md")).isEmpty();
        assertThat(index.incoming("B.md")).isEmpty();
        assertThat(index.incoming("Gibt es nicht.md")).isEmpty();
    }

    @Test
    void linkUeberAliasZaehltBeimRichtigenZiel() {
        var index = index(
                note("Sessions/Session 01.md", "Ein [[Der Graue]] war da."),
                note("NPCs/Varek der Graue.md", """
                        ---
                        aliases: [Der Graue]
                        ---
                        """));

        assertThat(index.sources("NPCs/Varek der Graue.md")).containsExactly("Sessions/Session 01.md");
    }

    @Test
    void notizOhneBacklinksLiefertLeereListe() {
        var index = index(note("A.md", "# A"));

        assertThat(index.incoming("A.md")).isNotNull().isEmpty();
        assertThat(index.sources("A.md")).isNotNull().isEmpty();
        assertThat(index.sources("Unbekannt.md")).isEmpty();
    }

    @Test
    void verweisAufSichSelbstIstKeinBacklink() {
        var index = index(note("Orte/Dornbach.md", "Siehe [[Dornbach#Geschichte]]"));

        assertThat(index.incoming("Orte/Dornbach.md")).isEmpty();
    }

    @Test
    void quellenSindSortiertUndUnabhaengigVonDerEingabe() {
        var index = index(
                note("Z.md", "[[Ziel]]"),
                note("M.md", "[[Ziel]] und nochmal [[Ziel|das Ziel]]"),
                note("A.md", "[[Ziel]]"),
                note("Ziel.md", "# Ziel"));

        assertThat(index.sources("Ziel.md")).containsExactly("A.md", "M.md", "Z.md");
        assertThat(index.incoming("Ziel.md")).extracting(ResolvedLink::sourcePath)
                .containsExactly("A.md", "M.md", "Z.md");
    }

    @Test
    void ergebnisLaesstSichVonAussenNichtAendern() {
        var index = index(
                note("A.md", "[[B]]"),
                note("B.md", "# B"));

        var incoming = index.incoming("B.md");

        assertThatThrownBy(() -> incoming.add(incoming.getFirst()))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    private BacklinkIndex index(ParsedNote... notes) {
        var list = List.of(notes);
        return new BacklinkIndex(list, new LinkResolver(list));
    }

    private ParsedNote note(String path, String content) {
        return parser.parse(path, content);
    }
}
