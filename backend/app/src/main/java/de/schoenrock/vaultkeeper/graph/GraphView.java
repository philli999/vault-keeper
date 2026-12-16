package de.schoenrock.vaultkeeper.graph;

import java.util.List;

public record GraphView(List<GraphNode> nodes, List<GraphEdge> edges) {
}
