package de.schoenrock.vaultkeeper.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/search")
public class SearchController {

    public final NoteQueryService noteQueryService;

    public SearchController(NoteQueryService noteQueryService){
        this.noteQueryService = noteQueryService;
    }

    @GetMapping
    public List<SearchHit> search(@RequestParam @NotBlank @Size(min = 2, max = 100) String q) {
        return noteQueryService.search((q));
    }
}
