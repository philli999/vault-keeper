package de.schoenrock.vaultkeeper.persistence;

import de.schoenrock.vaultkeeper.parser.LinkResolver;
import de.schoenrock.vaultkeeper.parser.ParsedNote;
import de.schoenrock.vaultkeeper.parser.ResolvedLink;
import de.schoenrock.vaultkeeper.parser.WikiLink;
import org.springframework.stereotype.Component;

@Component
public class NoteEntityMapper {

    public NoteEntity toEntity(ParsedNote note, LinkResolver resolver) {
        NoteEntity entity = new NoteEntity(
                note.path(), note.title(), note.category(),
                note.frontmatter(), note.body(), note.tags());

        for (WikiLink link : note.links()) {
            ResolvedLink resolved = resolver.resolve(note.path(), link);
            entity.addLink(new LinkEntity(
                    link.target(), link.heading(), link.displayText(), link.field(),
                    resolved.targetPath()));
        }
        return entity;
    }
}
