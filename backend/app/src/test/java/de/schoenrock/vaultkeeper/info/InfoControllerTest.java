package de.schoenrock.vaultkeeper.info;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import static org.assertj.core.api.Assertions.assertThat;

@WebMvcTest(
        controllers = InfoController.class,
        properties = {
                "vaultkeeper.info.name=Test Keeper",
                "vaultkeeper.info.version=9.9.9"
        }
)
@WithMockUser(roles = "DM")
@EnableConfigurationProperties(AppInfoProperties.class)
class InfoControllerTest {

    @Autowired
    MockMvcTester mvc;

    @Test
    void liefertNameUndVersionAusDerKonfiguration() {
        assertThat(mvc.get().uri("/api/info"))
                .hasStatusOk()
                .bodyJson()
                .isLenientlyEqualTo("""
                        { "name": "Test Keeper", "version": "9.9.9" }
                        """);
    }

    @Test
    void liefert404FuerUnbekanntenPfad() {
        assertThat(mvc.get().uri("/api/infos"))
                .hasStatus(HttpStatus.NOT_FOUND);
    }
}

