package de.schoenrock.vaultkeeper.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Notitzen")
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

    @Operation(
            summary = "Eine Notiz mit gerendertem HTML, Links und Backlinks",
            description = "Der Pfad ist der relative Pfad der Notiz im Vault und darf Schrägstriche "
                    + "enthalten, z. B. `NPCs/Elsa Brandt.md`. Leerzeichen als `%20` kodieren.")
    @ApiResponse(responseCode = "404", description = "Keine Notiz unter diesem Pfad")
    @GetMapping("/{*path}")
    public NoteDetail get(@PathVariable String path) {
        String notePath = path.substring(1);
        return notes.find(notePath).orElseThrow(() -> new NoteNotFoundException(notePath));
    }
}