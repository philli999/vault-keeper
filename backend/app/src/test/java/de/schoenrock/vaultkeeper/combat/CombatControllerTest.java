package de.schoenrock.vaultkeeper.combat;


import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

@WebMvcTest(CombatController.class)
@WithMockUser(roles = "DM")
class CombatControllerTest {

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    CombatService combatService;

    @Test
    void liefertDenAktuellenKampf() {
        UUID id = UUID.randomUUID();
        given(combatService.current()).willReturn(new Combat(
                List.of(new Combatant(id, "Mira", Side.PARTY, 15, 2, 18, 20, 16, List.of(), false, null)),
                1, id, 7));

        var json = assertThat(mvc.get().uri("/api/combat"))
                .hasStatusOk()
                .bodyJson();

        json.extractingPath("$.round").isEqualTo(1);
        json.extractingPath("$.version").isEqualTo(7);
        json.extractingPath("$.active").isEqualTo(id.toString());
        json.extractingPath("$.combatants[0].name").isEqualTo("Mira");
        json.extractingPath("$.combatants[0].hp").isEqualTo(18);
        json.extractingPath("$.combatants[0].side").isEqualTo("PARTY");
    }
}
