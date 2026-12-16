package de.schoenrock.vaultkeeper.graph;

import de.schoenrock.vaultkeeper.persistence.LinkEntity;
import de.schoenrock.vaultkeeper.persistence.NoteEntity;
import de.schoenrock.vaultkeeper.persistence.NoteRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@Transactional(readOnly = true)
public class GraphService {

    private final NoteRepository notes;

    GraphService(NoteRepository notes) {
        this.notes = notes;
    }

    public GraphView graph() {
        List<NoteEntity> all = notes.findAllWithLinks();
        Set<String> paths = all.stream().map(NoteEntity::getPath).collect(Collectors.toSet());

        Set<GraphEdge> edges = new LinkedHashSet<>();
        for (NoteEntity note : all) {
            for (LinkEntity link : note.getLinks()) {
                String target = link.getTargetPath();
                if (target != null && !target.equals(note.getPath()) && paths.contains(target)) {
                    edges.add(new GraphEdge(note.getPath(), target));
                }
            }
        }

        Map<String, Long> degree = edges.stream()
                .flatMap(e -> Stream.of(e.source(), e.target()))
                .collect(Collectors.groupingBy(path -> path, Collectors.counting()));

        List<GraphNode> nodes = all.stream()
                .map(note -> new GraphNode(
                        note.getPath(),
                        note.getTitle(),
                        note.getCategory(),
                        degree.getOrDefault(note.getPath(), 0L).intValue()))
                .toList();
        return new GraphView(nodes, List.copyOf(edges));
    }
}
