package de.schoenrock.vaultkeeper.api;


import de.schoenrock.vaultkeeper.vault.IssueView;
import de.schoenrock.vaultkeeper.vault.VaultService;
import de.schoenrock.vaultkeeper.vault.VaultSnapshot;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Warnungen")
@RestController
@RequestMapping("/api/issues")
public class IssueController {

    private final VaultService vault;

    public IssueController(VaultService vault) {
        this.vault = vault;
    }

    @Operation(summary = "Alle Fehler und Warnungen des Parsers, Fehler zuerst")
    @GetMapping
    public List<IssueView> list() {
        return vault.snapshot()
                .map(VaultSnapshot::issueViews)
                .orElse(List.of());
    }
}
