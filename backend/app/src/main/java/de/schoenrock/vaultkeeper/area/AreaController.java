package de.schoenrock.vaultkeeper.area;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Bereiche")
@RestController
@RequestMapping("/api/areas")
class AreaController {

    private  final AreaService service;

    AreaController(AreaService service) {
        this.service = service;
    }

    @Operation(summary = "Alle Bereiche mit ihren Spalten, in der Reihenfolge der Navigation")
    @GetMapping
    List<AreaView> list() {
        return service.views();
    }

    @Operation(summary = "Die Zeilen eines Bereichs, nur mit den Werten seiner Spalten")
    @ApiResponse(responseCode = "404", description = "Kein Bereich mit diesem Schlüssel")
    @GetMapping("/{key}/rows")
    List<AreaRow> rows(@PathVariable String key) {
        return service.rows(key);
    }
}