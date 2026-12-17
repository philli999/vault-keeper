package de.schoenrock.vaultkeeper.web;

import de.schoenrock.vaultkeeper.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;

@SpringBootTest(properties = "vaultkeeper.vault.watch=false")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SpaFallbackTest {

    @Autowired
    MockMvcTester mvc;

    @Test
    void routeVonAngularLiefertIndexHtml() {
        assertThat(mvc.get().uri("/graph"))
                .hasStatusOk()
                .bodyText().contains("app-root");
    }

    @Test
    void notizPfadMitLeerzeichenLiefertIndexHtml() {
        assertThat(mvc.get().uri("/notes/NPCs/Elsa Brandt"))
                .hasStatusOk()
                .bodyText().contains("app-root");
    }

    @Test
    void unbekannterApiPfadBleibt404() {
        assertThat(mvc.get().uri("/api/gibtsnicht").with(httpBasic("dm", "dm")))
                .hasStatus(HttpStatus.NOT_FOUND);
    }
}
