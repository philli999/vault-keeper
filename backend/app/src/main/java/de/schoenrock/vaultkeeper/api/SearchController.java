package de.schoenrock.vaultkeeper.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Suche")
@RestController
@RequestMapping("/api/search")
public class SearchController {

    public final NoteQueryService noteQueryService;

    public SearchController(NoteQueryService noteQueryService){
        this.noteQueryService = noteQueryService;
    }

    @Operation(
            summary = "Volltextsuche über Titel und Text",
            description = "Unterstützt `-wort` zum Ausschließen und `\"wort folge\"` für Phrasen. "
                    + "Deutsche Wortformen werden gefunden, \"Mühlen\" findet auch \"Mühle\". "
                    + "Fundstellen im Ausschnitt sind mit « und » markiert.")
    @GetMapping
    public List<SearchHit> search(@RequestParam @NotBlank @Size(min = 2, max = 100) String q) {
        return noteQueryService.search((q));
    }
}
