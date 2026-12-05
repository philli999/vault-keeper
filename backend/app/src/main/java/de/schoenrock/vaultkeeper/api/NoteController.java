package de.schoenrock.vaultkeeper.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/notes")
public class NoteController {

    private final NoteQueryService notes;

    public NoteController(NoteQueryService notes) {
        this.notes = notes;
    }

    @GetMapping
    @Size(max = 50)
    public List<NoteSummary> list(@RequestParam(required = false) String category,
                                  @RequestParam(required = false) String tag) {
        return notes.list(category, tag);
    }

    @GetMapping("/{*path}")
    public NoteDetail get(@PathVariable String path) {
        String notePath = path.substring(1);
        return notes.find(notePath).orElseThrow(() -> new NoteNotFoundException(notePath));
    }
}