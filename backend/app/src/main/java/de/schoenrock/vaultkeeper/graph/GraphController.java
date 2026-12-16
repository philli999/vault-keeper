package de.schoenrock.vaultkeeper.graph;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/graph")
@Tag(name = "Graph")
class GraphController {

    private final GraphService service;

    GraphController(GraphService service) {
        this.service = service;
    }

    @GetMapping
    GraphView graph() {
        return service.graph();
    }
}