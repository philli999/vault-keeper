package de.schoenrock.vaultkeeper.api;

import de.schoenrock.vaultkeeper.vault.AttachmentStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

@WebMvcTest(AttachmentController.class)
@WithMockUser(roles = "DM")
class AttachmentControllerTest {

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    AttachmentStore store;

    @TempDir
    Path dir;

    @Test
    void liefertBildMitPassendemTyp() throws IOException {
        Path file = Files.write(dir.resolve("Karte.png"), new byte[] {1, 2, 3});
        given(store.find("Karte.png")).willReturn(Optional.of(file));

        assertThat(mvc.get().uri("/api/attachments/Karte.png"))
                .hasStatusOk()
                .hasContentType(MediaType.IMAGE_PNG)
                .hasHeader("Cache-Control", "max-age=3600, private");
    }

    @Test
    void dekodiertLeerzeichenImNamen() throws IOException {
        Path file = Files.write(dir.resolve("Karte von Dornbach.png"), new byte[] {1});
        given(store.find("Karte von Dornbach.png")).willReturn(Optional.of(file));

        assertThat(mvc.get().uri("/api/attachments/Karte von Dornbach.png")).hasStatusOk();
    }

    @Test
    void unbekannterNameErgibt404() {
        assertThat(mvc.get().uri("/api/attachments/Gibt es nicht.png"))
                .hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void pfadAusDemVaultHinausWirdAbgelehnt() {
        assertThat(mvc.get().uri("/api/attachments/../application.yaml"))
                .hasStatus4xxClientError();
    }
}
