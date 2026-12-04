package de.schoenrock.vaultkeeper.persistence;

import de.schoenrock.vaultkeeper.parser.LinkResolver;
import de.schoenrock.vaultkeeper.parser.NoteParser;
import de.schoenrock.vaultkeeper.parser.ParsedNote;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.groups.Tuple.tuple;

class NoteEntityMapperTest {

    private final NoteParser parser = new NoteParser();
    private final NoteEntityMapper mapper = new NoteEntityMapper();

    private final ParsedNote dorf = parser.parse("Orte/Dorf.md", """
            ---
            category: location
            tags: [handel, fluss]
            ---
            Hier wohnt [[Greta|die Müllerin]]. Den [[Niemand]] gibt es nicht.
            """);

    private final ParsedNote greta = parser.parse("Greta.md", """
            ---
            category: npc
            ---
            Müllerin.
            """);

    private final LinkResolver resolver = new LinkResolver(List.of(dorf, greta));

    @Test
    void mapsNoteFields() {
        NoteEntity entity = mapper.toEntity(dorf, resolver);

        assertThat(entity.getPath()).isEqualTo("Orte/Dorf.md");
        assertThat(entity.getCategory()).isEqualTo("location");
        assertThat(entity.getTags()).containsExactly("handel", "fluss");
        assertThat(entity.getFrontmatter()).containsEntry("category", "location");
    }

    @Test
    void mapsLinksWithResolvedTarget() {
        NoteEntity entity = mapper.toEntity(dorf, resolver);

        assertThat(entity.getLinks())
                .extracting(LinkEntity::getTarget, LinkEntity::getDisplayText, LinkEntity::getTargetPath)
                .containsExactly(
                        tuple("Greta", "die Müllerin", "Greta.md"),
                        tuple("Niemand", null, null));
    }

    @Test
    void linksPointBackToTheirNote() {
        NoteEntity entity = mapper.toEntity(dorf, resolver);

        assertThat(entity.getLinks())
                .isNotEmpty()
                .allSatisfy(link -> assertThat(link.getSource()).isSameAs(entity));
    }
}