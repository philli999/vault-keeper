package de.schoenrock.vaultkeeper.combat;


import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Kampf")
@RestController
@RequestMapping("/api/combat")
class CombatController {

    private final CombatService combatService;

    CombatController(CombatService combatService){
        this.combatService = combatService;
    }

    @GetMapping
    public Combat getCombat(){
        return combatService.current();
    }

    @GetMapping("/players")
    public PlayerView getPlayerView() {
        return PlayerView.of(combatService.current());
    }
}
