package de.schoenrock.vaultkeeper.live;

import de.schoenrock.vaultkeeper.StompTestClient;
import de.schoenrock.vaultkeeper.TestcontainersConfiguration;
import de.schoenrock.vaultkeeper.persistence.NoteRepository;
import de.schoenrock.vaultkeeper.vault.VaultChangedEvent;
import de.schoenrock.vaultkeeper.vault.VaultService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Import;
import org.springframework.messaging.simp.stomp.StompSession;

import java.time.Duration;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static de.schoenrock.vaultkeeper.StompTestClient.collectInto;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

@SpringBootTest(webEnvironment = RANDOM_PORT, properties = "vaultkeeper.vault.watch=false")
@Import(TestcontainersConfiguration.class)
class LiveSyncIntegrationTest {

    @LocalServerPort
    int port;

    @Autowired
    ApplicationEventPublisher publisher;

    @Autowired
    VaultService vaultService;

    @Autowired
    NoteRepository noteRepository;

    @Test
    void sendetAenderungenAnAbonnenten() throws Exception {
        StompSession session = StompTestClient.connect(port, true);

        BlockingQueue<String> messages = new LinkedBlockingQueue<>();
        session.subscribe("/topic/vault", collectInto(messages));

        var event = new VaultChangedEvent(vaultService.current(), Set.of("Orte/Dornbach.md"), Set.of());
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            publisher.publishEvent(event);
            assertThat(messages.poll(200, TimeUnit.MILLISECONDS)).contains("Orte/Dornbach.md");
        });

        assertThat(noteRepository.findById("Orte/Dornbach.md")).isPresent();
        session.disconnect();
    }
}
