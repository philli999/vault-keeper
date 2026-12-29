package de.schoenrock.vaultkeeper.area;

import de.schoenrock.vaultkeeper.persistence.LinkEntity;
import de.schoenrock.vaultkeeper.persistence.NoteEntity;
import de.schoenrock.vaultkeeper.persistence.NoteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@Transactional(readOnly = true)
public class AreaService {

    /** Genau ein Wikilink, wie er in einem Feld der Frontmatter steht: [[Ziel#Abschnitt|Text]]. */
    private static final Pattern SINGLE_WIKILINK =
            Pattern.compile("^\\[\\[([^\\]|#]+)(?:#[^\\]|]*)?(?:\\|([^\\]]+))?]]$");

    private final AreaCatalog catalog;
    private final NoteRepository notes;

    public AreaService(AreaCatalog catalog, NoteRepository notes) {
        this.catalog = catalog;
        this.notes = notes;
    }

    public List<AreaView> views() {
        return catalog.all().stream()
                .map(area -> AreaView.of(area, notesOf(area).size()))
                .toList();
    }

    public List<AreaRow> rows(String key) {
        Area area = catalog.find(key).orElseThrow(() -> new AreaNotFoundException(key));
        return notesOf(area).stream()
                .map(note -> toRow(area, note))
                .toList();
    }

    private List<NoteEntity> notesOf(Area area) {
        return notes.findByCategoryOrderByTitle(area.category()).stream()
                .filter(note -> area.filter().matches(note.getFrontmatter()))
                .toList();
    }

    private AreaRow toRow(Area area, NoteEntity note) {
        Map<String, Object> values = new LinkedHashMap<>();
        for (Column column : area.columns()) {
            Object value = note.getFrontmatter().get(column.field());
            if (value == null) {
                continue;
            }
            values.put(column.field(), column.type() == ColumnType.LINK
                    ? toLinks(value, linksIn(note, column.field()))
                    : value);
        }
        return new AreaRow(note.getPath(), note.getTitle(), values);
    }

    private static List<LinkEntity> linksIn(NoteEntity note, String field) {
        return note.getLinks().stream()
                .filter(link -> field.equals(link.getField()))
                .toList();
    }

    /** Ein Wert oder eine Liste von Werten wird zu LinkValue oder List<LinkValue>. */
    private static Object toLinks(Object value, List<LinkEntity> links) {
        if (value instanceof List<?> list) {
            return list.stream().map(element -> toLink(element, links)).toList();
        }
        return toLink(value, links);
    }

    private static LinkValue toLink(Object value, List<LinkEntity> links) {
        String text = String.valueOf(value).strip();
        Matcher match = SINGLE_WIKILINK.matcher(text);
        if (!match.matches()) {
            return new LinkValue(text, null);           // Text ohne Link, etwa "unbekannt"
        }
        String target = match.group(1).strip();
        String alias = match.group(2);
        String path = links.stream()
                .filter(link -> link.getTarget().equalsIgnoreCase(target))
                .findFirst()
                .map(LinkEntity::getTargetPath)
                .orElse(null);
        return new LinkValue(alias != null ? alias.strip() : target, path);
    }
}