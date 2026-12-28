package de.schoenrock.vaultkeeper.vault;

import de.schoenrock.vaultkeeper.parser.BacklinkIndex;
import de.schoenrock.vaultkeeper.parser.LinkResolver;
import de.schoenrock.vaultkeeper.parser.NoteParser;
import de.schoenrock.vaultkeeper.parser.ParsedNote;
import de.schoenrock.vaultkeeper.parser.Severity;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

class VaultSnapshotTest {

    private static final NoteParser PARSER = new NoteParser();

    /**
     * Vier Notizen: kaputtes YAML (Fehler), ein Ort ohne kind (Warnung)
     * und zwei NPCs mit demselben Namen (Warnung des Resolvers, ohne Pfad).
     */
    static VaultSnapshot snapshotMitWarnungen() {
        return snapshot(
                PARSER.parse("Orte/Mühle.md", """
                        ---
                        category: location
                        ---
                        Am Bach.
                        """),
                PARSER.parse("NPCs/Kaputt.md", """
                        ---
                        category: [npc
                        ---
                        Text.
                        """),
                PARSER.parse("NPCs/Greta.md", """
                        ---
                        category: npc
                        ---
                        Müllerin.
                        """),
                PARSER.parse("Zettel/Greta.md", """
                        ---
                        category: npc
                        ---
                        Eine andere Greta.
                        """));
    }

    static VaultSnapshot snapshot(ParsedNote... parsed) {
        List<ParsedNote> notes = List.of(parsed);
        LinkResolver resolver = new LinkResolver(notes);
        return new VaultSnapshot(notes, resolver, new BacklinkIndex(notes, resolver), Instant.now());
    }

    @Test
    void fehlerStehenVorWarnungen() {
        List<IssueView> issues = snapshotMitWarnungen().issueViews();

        assertThat(issues.getFirst().severity()).isEqualTo(Severity.ERROR);
        assertThat(issues.getFirst().path()).isEqualTo("NPCs/Kaputt.md");
        assertThat(issues)
                .extracting(IssueView::severity)
                .isSortedAccordingTo((a, b) -> b.compareTo(a));
    }

    @Test
    void warnungEinerNotizHatPfadUndTitel() {
        assertThat(snapshotMitWarnungen().issueViews())
                .filteredOn(issue -> "Orte/Mühle.md".equals(issue.path()))
                .singleElement()
                .satisfies(issue -> {
                    assertThat(issue.title()).isEqualTo("Mühle");
                    assertThat(issue.severity()).isEqualTo(Severity.WARNING);
                    assertThat(issue.message()).contains("kind");
                });
    }

    @Test
    void warnungenDesResolversStehenOhnePfadAmEnde() {
        List<IssueView> issues = snapshotMitWarnungen().issueViews();

        assertThat(issues.getLast().path()).isNull();
        assertThat(issues.getLast().title()).isNull();
        assertThat(issues.getLast().message()).contains("Greta", "mehrfach");
    }

    @Test
    void warnungenSindInnerhalbDerSchwereNachPfadSortiert() {
        List<String> pfade = snapshotMitWarnungen().issueViews().stream()
                .filter(issue -> issue.severity() == Severity.WARNING)
                .map(IssueView::path)
                .filter(Objects::nonNull)
                .toList();

        assertThat(pfade).isSorted();
    }

    @Test
    void issueViewsFuerEinenPfadLiefertNurDessenWarnungen() {
        assertThat(snapshotMitWarnungen().issueViews("Orte/Mühle.md"))
                .isNotEmpty()
                .allSatisfy(issue -> assertThat(issue.path()).isEqualTo("Orte/Mühle.md"));
    }

    @Test
    void issueViewsFuerUnbekanntenPfadIstLeer() {
        assertThat(snapshotMitWarnungen().issueViews("Gibt/Es nicht.md")).isEmpty();
    }

    @Test
    void sauberesVaultHatKeineWarnungen() {
        VaultSnapshot sauber = snapshot(PARSER.parse("NPCs/Greta.md", """
                ---
                category: npc
                ---
                Müllerin.
                """));

        assertThat(sauber.issueViews()).isEmpty();
    }
}
