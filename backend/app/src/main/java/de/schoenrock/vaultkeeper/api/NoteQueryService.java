package de.schoenrock.vaultkeeper.api;

import de.schoenrock.vaultkeeper.persistence.LinkEntity;
import de.schoenrock.vaultkeeper.persistence.LinkRepository;
import de.schoenrock.vaultkeeper.persistence.NoteEntity;
import de.schoenrock.vaultkeeper.persistence.NoteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class NoteQueryService {

    private final NoteRepository notes;
    private final LinkRepository links;
    private final MarkdownRenderer markdown;

    public NoteQueryService(NoteRepository notes, LinkRepository links, MarkdownRenderer markdown) {
        this.notes = notes;
        this.links = links;
        this.markdown = markdown;
    }

    public List<NoteSummary> list(String category, String tag) {
        return notes.findFiltered(category, tag).stream()
                .map(note -> new NoteSummary(
                        note.getPath(),
                        note.getTitle(),
                        note.getCategory(),
                        new LinkedHashSet<>(note.getTags())))
                .toList();
    }

    public Optional<NoteDetail> find(String path) {
        return notes.findById(path).map(this::toDetail);
    }

    private NoteDetail toDetail(NoteEntity note) {
        List<LinkView> linkViews = note.getLinks().stream()
                .map(link -> new LinkView(link.getTarget(), link.getDisplayText(), link.getTargetPath(), link.getField()))
                .toList();

        Map<String, String> targets = note.getLinks().stream()
                .filter(link -> link.getTargetPath() != null)
                .collect(Collectors.toMap(
                        link -> link.getTarget().toLowerCase(Locale.ROOT),
                        LinkEntity::getTargetPath,
                        (first, second) -> first));

        List<NoteRef> backlinks = notes.findAllById(links.findBacklinkSources(note.getPath())).stream()
                .sorted(Comparator.comparing(NoteEntity::getTitle))
                .map(source -> new NoteRef(source.getPath(), source.getTitle()))
                .toList();

        return new NoteDetail(
                note.getPath(), note.getTitle(), note.getCategory(),
                note.getFrontmatter(), new LinkedHashSet<>(note.getTags()),
                markdown.render(note.getBody(), targets, note.getTitle()),
                linkViews, backlinks);
    }

    public List<SearchHit> search(String q) {
        return notes.search(q).stream()
                .map(hit -> new SearchHit(hit.getPath(), hit.getTitle(), hit.getCategory(), hit.getSnippet()))
                .toList();
    }
}
