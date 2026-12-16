package de.schoenrock.vaultkeeper.combat;

import de.schoenrock.vaultkeeper.StompTestClient;
import de.schoenrock.vaultkeeper.TestcontainersConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static de.schoenrock.vaultkeeper.StompTestClient.collectInto;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;
import static org.springframework.util.MimeTypeUtils.APPLICATION_JSON;

@SpringBootTest(webEnvironment = RANDOM_PORT, properties = "vaultkeeper.vault.watch=false")
@Import(TestcontainersConfiguration.class)
class CombatStompSecurityTest {

    @LocalServerPort
    int port;

    @Autowired
    CombatService service;

    StompSession dm;
    StompSession player;

    @BeforeEach
    void connect() throws Exception {
        dm = StompTestClient.connect(port, true);
        player = StompTestClient.connect(port, false);
    }

    @AfterEach
    void disconnect() {
        if (dm.isConnected()) dm.disconnect();
        if (player.isConnected()) player.disconnect();
    }

    @Test
    void spielerSiehtKeineVerstecktenGegner() {
        List<String> messages = new CopyOnWriteArrayList<>();
        player.subscribe("/topic/combat/players", collectInto(new ListQueue(messages)));

        // Warten, bis das Abonnement des Spielers steht
        await().atMost(Duration.ofSeconds(5)).until(() -> {
            send(dm, "{\"type\":\"end\"}");
            return !messages.isEmpty();
        });

        send(dm, add("Goblin", false));
        send(dm, add("Hinterhalt-Ork", true));

        await().atMost(Duration.ofSeconds(5))
                .until(() -> messages.stream().anyMatch(m -> m.contains("Goblin")) && messages.size() >= 3);
        await().during(Duration.ofMillis(300)).atMost(Duration.ofSeconds(2))
                .until(() -> messages.stream().noneMatch(m -> m.contains("Hinterhalt-Ork")));
    }

    @Test
    void spielerDarfKeineBefehleSenden() {
        service.apply(new CombatCommand.End());

        send(player, add("Spion", false));

        await().during(Duration.ofMillis(500)).atMost(Duration.ofSeconds(2))
                .until(() -> service.current().combatants().stream().noneMatch(c -> c.name().equals("Spion")));
    }

    @Test
    void spielerBekommtDenVollenKampfNicht() throws InterruptedException {
        BlockingQueue<String> messages = new LinkedBlockingQueue<>();
        player.subscribe("/topic/combat", collectInto(messages));

        send(dm, "{\"type\":\"end\"}");
        send(dm, add("Goblin", false));

        assertThat(messages.poll(1, TimeUnit.SECONDS)).isNull();
    }

    private static void send(StompSession session, String json) {
        if (!session.isConnected()) {
            return;
        }
        StompHeaders headers = new StompHeaders();
        headers.setDestination("/app/combat");
        headers.setContentType(APPLICATION_JSON);
        session.send(headers, json.getBytes(StandardCharsets.UTF_8));
    }

    private static String add(String name, boolean hidden) {
        return """
                {"type":"add","name":"%s","side":"ENEMY","initiative":10,"initiativeBonus":0,
                 "maxHp":7,"ac":15,"hidden":%s,"notePath":null}
                """.formatted(name, hidden);
    }

    /** Erlaubt collectInto, in eine normale Liste zu schreiben. */
    private static final class ListQueue extends LinkedBlockingQueue<String> {
        private final List<String> target;
        ListQueue(List<String> target) { this.target = target; }
        @Override public boolean add(String s) { return target.add(s); }
    }
}