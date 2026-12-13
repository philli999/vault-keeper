package de.schoenrock.vaultkeeper;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.client.RestClient;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Baut STOMP-Verbindungen für Integrationstests auf, so wie der Browser es tut:
 * erst über /api/csrf eine Session mit CSRF-Token holen, dann den Handshake mit dem
 * Session-Cookie und den CONNECT mit dem Token.
 */
public final class StompTestClient {

    private static final String DM_USERNAME = "dm";
    private static final String DM_PASSWORD = "dm";

    private StompTestClient() {
    }

    public static StompSession connect(int port, boolean asDm) throws Exception {
        RestClient.RequestHeadersSpec<?> request = RestClient.create("http://localhost:" + port)
                .get()
                .uri("/api/csrf");
        if (asDm) {
            request = request.headers(h -> h.setBasicAuth(DM_USERNAME, DM_PASSWORD));
        }
        ResponseEntity<Map<String, Object>> response = request.retrieve()
                .toEntity(new ParameterizedTypeReference<>() {});

        String setCookie = response.getHeaders().getFirst(HttpHeaders.SET_COOKIE);
        if (setCookie == null) {
            throw new IllegalStateException("/api/csrf hat keine Session angelegt");
        }
        String sessionCookie = setCookie.split(";")[0];
        Map<String, Object> token = response.getBody();

        WebSocketHttpHeaders handshake = new WebSocketHttpHeaders();
        handshake.add(HttpHeaders.COOKIE, sessionCookie);
        if (asDm) {
            // Basic Auth landet nicht in der Session, deshalb auch beim Handshake mitschicken
            handshake.setBasicAuth(DM_USERNAME, DM_PASSWORD);
        }

        StompHeaders connect = new StompHeaders();
        connect.add((String) token.get("headerName"), (String) token.get("token"));

        return new WebSocketStompClient(new StandardWebSocketClient())
                .connectAsync("ws://localhost:" + port + "/ws", handshake, connect,
                        new StompSessionHandlerAdapter() {})
                .get(5, TimeUnit.SECONDS);
    }

    public static StompFrameHandler collectInto(BlockingQueue<String> queue) {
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
