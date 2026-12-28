package de.schoenrock.vaultkeeper.api;

import de.schoenrock.vaultkeeper.markdown.EmbedSource;
import de.schoenrock.vaultkeeper.markdown.EmbeddedNote;
import de.schoenrock.vaultkeeper.markdown.MarkdownRenderer;
import de.schoenrock.vaultkeeper.markdown.RenderedNote;
import de.schoenrock.vaultkeeper.parser.WikiLink;
import de.schoenrock.vaultkeeper.persistence.LinkEntity;
import de.schoenrock.vaultkeeper.persistence.LinkRepository;
import de.schoenrock.vaultkeeper.persistence.NoteEntity;
import de.schoenrock.vaultkeeper.persistence.NoteRepository;
import de.schoenrock.vaultkeeper.vault.VaultService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class NoteQueryService {

    private final NoteRepository notes;
    private final LinkRepository links;
    private final MarkdownRenderer markdown;
    private final VaultService vault;

    public NoteQueryService(NoteRepository notes, LinkRepository links, MarkdownRenderer markdown, VaultService vault) {
        this.notes = notes;
        this.links = links;
        this.markdown = markdown;
        this.vault = vault;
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

        List<NoteRef> backlinks = notes.findAllById(links.findBacklinkSources(note.getPath())).stream()
                .sorted(Comparator.comparing(NoteEntity::getTitle))
                .map(source -> new NoteRef(source.getPath(), source.getTitle()))
                .toList();

        Set<String> embedded = new LinkedHashSet<>();
        EmbedSource source = embedsFor(note);
        EmbedSource recording = target -> source.load(target).map(e -> {
            embedded.add(e.path());
            return e;
        });
        RenderedNote rendered = markdown.render(note.getBody(), targetsOf(note), note.getTitle(), recording);

        return new NoteDetail(
                note.getPath(), note.getTitle(), note.getCategory(),
                note.getFrontmatter(), new LinkedHashSet<>(note.getTags()),
                rendered.html(),
                linkViews, backlinks, List.copyOf(embedded), rendered.toc(),
                vault.snapshot().map(s -> s.issueViews(note.getPath())).orElse(List.of()));
    }

    public List<SearchHit> search(String q) {
        return notes.search(q).stream()
                .map(hit -> new SearchHit(hit.getPath(), hit.getTitle(), hit.getCategory(), hit.getSnippet()))
                .toList();
    }

    private static Map<String, String> targetsOf(NoteEntity note) {
        return note.getLinks().stream()
                .filter(link -> link.getTargetPath() != null)
                .collect(Collectors.toMap(
                        link -> link.getTarget().toLowerCase(Locale.ROOT),
                        LinkEntity::getTargetPath,
                        (first, second) -> first));
    }

    private EmbedSource embedsFor(NoteEntity source) {
        return target -> {
            String path = vault.current().resolver()
                    .resolve(source.getPath(), new WikiLink(target, null, null, null))
                    .targetPath();
            return Optional.ofNullable(path)
                    .flatMap(notes::findById)
                    .map(n -> new EmbeddedNote(n.getPath(), n.getTitle(), n.getBody(), targetsOf(n)));
        };
    }
}
