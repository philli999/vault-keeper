package de.schoenrock.vaultkeeper.combat;

import de.schoenrock.vaultkeeper.TestcontainersConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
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
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

@SpringBootTest(webEnvironment = RANDOM_PORT, properties = "vaultkeeper.vault.watch=false")
@Import(TestcontainersConfiguration.class)
class CombatMessagingIntegrationTest {

    @LocalServerPort
    int port;

    StompSession session;
    BlockingQueue<String> combatMessages = new LinkedBlockingQueue<>();
    BlockingQueue<String> errors = new LinkedBlockingQueue<>();

    @BeforeEach
    void connect() throws Exception {
        session = new WebSocketStompClient(new StandardWebSocketClient())
                .connectAsync("ws://localhost:" + port + "/ws", new StompSessionHandlerAdapter() {})
                .get(5, TimeUnit.SECONDS);
        session.subscribe("/topic/combat", collectInto(combatMessages));
        session.subscribe("/user/queue/errors", collectInto(errors));

        // Warten, bis das Abonnement steht: "end" ist harmlos und darf mehrfach kommen
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            send("{\"type\":\"end\"}");
            assertThat(combatMessages.poll(200, TimeUnit.MILLISECONDS)).isNotNull();
        });
        combatMessages.clear();
    }

    @AfterEach
    void disconnect() {
        session.disconnect();
    }

    @Test
    void befehlAendertDenKampfUndAlleBekommenDenNeuenStand() throws Exception {
        send("""
                {"type":"add","name":"Goblin","side":"ENEMY","initiative":12,
                 "initiativeBonus":2,"maxHp":7,"ac":15,"hidden":false,"notePath":null}
                """);

        String message = combatMessages.poll(5, TimeUnit.SECONDS);
        assertThat(message).contains("\"name\":\"Goblin\"").contains("\"hp\":7");
    }

    @Test
    void fehlerGehtNurAnDenAbsender() throws Exception {
        send("{\"type\":\"damage\",\"id\":\"00000000-0000-0000-0000-000000000000\",\"amount\":5}");

        assertThat(errors.poll(5, TimeUnit.SECONDS)).contains("Unbekannter Kampfteilnehmer");
        assertThat(combatMessages.poll(500, TimeUnit.MILLISECONDS)).isNull();
    }

    private void send(String json) {
        StompHeaders headers = new StompHeaders();
        headers.setDestination("/app/combat");
        headers.setContentType(org.springframework.util.MimeTypeUtils.APPLICATION_JSON);
        session.send(headers, json.getBytes(StandardCharsets.UTF_8));
    }

    private static StompFrameHandler collectInto(BlockingQueue<String> queue) {
        return new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return byte[].class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                queue.add(new String((byte[]) payload, StandardCharsets.UTF_8));
            }
        };
    }
}