package de.schoenrock.vaultkeeper;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;

@SpringBootTest(properties = "vaultkeeper.vault.watch=false")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SecurityTest {

    @Autowired
    MockMvcTester mvc;

    @Test
    void unangemeldetSiehtKeineNotizen() {
        assertThat(mvc.get().uri("/api/notes")).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void unangemeldetSiehtDieSpieleransicht() {
        assertThat(mvc.get().uri("/api/combat/players")).hasStatus(HttpStatus.OK);
    }

    @Test
    void unangemeldetSiehtDenVollenKampfNicht() {
        assertThat(mvc.get().uri("/api/combat")).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void spielleiterSiehtNotizen() {
        assertThat(mvc.get().uri("/api/notes").with(httpBasic("dm", "dm"))).hasStatus(HttpStatus.OK);
    }

    @Test
    void loginMitCsrfTokenKlappt() {
        assertThat(mvc.post().uri("/api/login").param("username", "dm").param("password", "dm").with(csrf()))
                .hasStatus(HttpStatus.NO_CONTENT);
    }

    @Test
    void loginMitFalschemPasswortWirdAbgelehnt() {
        assertThat(mvc.post().uri("/api/login").param("username", "dm").param("password", "falsch").with(csrf()))
                .hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void loginOhneCsrfTokenWirdAbgelehnt() {
        assertThat(mvc.post().uri("/api/login").param("username", "dm").param("password", "dm"))
                .hasStatus(HttpStatus.FORBIDDEN);
    }

    @Test
    void unangemeldetSiehtKeineAnhaenge() {
        assertThat(mvc.get().uri("/api/attachments/Karte.png")).hasStatus(HttpStatus.UNAUTHORIZED);
    }
}