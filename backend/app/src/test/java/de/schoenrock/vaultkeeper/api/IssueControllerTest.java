package de.schoenrock.vaultkeeper.api;

import de.schoenrock.vaultkeeper.parser.NoteParser;
import de.schoenrock.vaultkeeper.parser.ParsedNote;
import de.schoenrock.vaultkeeper.parser.LinkResolver;
import de.schoenrock.vaultkeeper.parser.BacklinkIndex;
import de.schoenrock.vaultkeeper.vault.VaultService;
import de.schoenrock.vaultkeeper.vault.VaultSnapshot;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

@WebMvcTest(IssueController.class)
@WithMockUser(roles = "DM")
class IssueControllerTest {

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    VaultService vault;

    private final NoteParser parser = new NoteParser();

    @Test
    void liefertFehlerVorWarnungen() {
        List<ParsedNote> notes = List.of(
                parser.parse("Orte/Mühle.md", """
                        ---
                        category: location
                        ---
                        Am Bach.
                        """),
                parser.parse("NPCs/Kaputt.md", """
                        ---
                        category: [npc
                        ---
                        Text.
                        """));
        LinkResolver resolver = new LinkResolver(notes);
        given(vault.snapshot()).willReturn(Optional.of(
                new VaultSnapshot(notes, resolver, new BacklinkIndex(notes, resolver), Instant.now())));

        var json = assertThat(mvc.get().uri("/api/issues")).hasStatusOk().bodyJson();
        json.extractingPath("$[0].severity").isEqualTo("ERROR");
        json.extractingPath("$[0].path").isEqualTo("NPCs/Kaputt.md");
        json.extractingPath("$[-1].severity").isEqualTo("WARNING");
        json.extractingPath("$[-1].path").isEqualTo("Orte/Mühle.md");
        json.extractingPath("$[-1].title").isEqualTo("Mühle");
    }

    @Test
    void liefertLeereListeSolangeDerVaultLaedt() {
        given(vault.snapshot()).willReturn(Optional.empty());

        assertThat(mvc.get().uri("/api/issues"))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.length()").isEqualTo(0);
    }

}
