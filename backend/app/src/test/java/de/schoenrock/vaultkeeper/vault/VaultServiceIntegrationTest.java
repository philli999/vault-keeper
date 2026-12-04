package de.schoenrock.vaultkeeper.vault;

import de.schoenrock.vaultkeeper.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class VaultServiceIntegrationTest {

    @Autowired
    VaultService service;

    @Test
    void loadsDemoVaultOnStartup() {
        VaultSnapshot snapshot = service.current();

        assertThat(snapshot.notes()).hasSize(27);
        assertThat(snapshot.backlinks().sources("Orte/Dornbach.md")).hasSize(9);
    }
}
