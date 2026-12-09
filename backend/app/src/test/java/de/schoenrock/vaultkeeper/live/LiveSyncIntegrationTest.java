package de.schoenrock.vaultkeeper.live;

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
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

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
        var client = new WebSocketStompClient(new StandardWebSocketClient());
        StompSession session = client
                .connectAsync("ws://localhost:" + port + "/ws", new StompSessionHandlerAdapter() {})
                .get(5, TimeUnit.SECONDS);

        BlockingQueue<String> messages = new LinkedBlockingQueue<>();
        session.subscribe("/topic/vault", new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return byte[].class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                messages.add(new String((byte[]) payload, StandardCharsets.UTF_8));
            }
        });

        var event = new VaultChangedEvent(vaultService.current(), Set.of("Orte/Dornbach.md"), Set.of());
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            publisher.publishEvent(event);
            assertThat(messages.poll(200, TimeUnit.MILLISECONDS)).contains("Orte/Dornbach.md");
        });

        assertThat(noteRepository.findById("Orte/Dornbach.md")).isPresent();
        session.disconnect();
    }
}