package de.schoenrock.vaultkeeper.vault;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

class ChangeDebouncerTest {

    List<VaultChanges> batches = new CopyOnWriteArrayList<>();
    ChangeDebouncer debouncer = new ChangeDebouncer(Duration.ofMillis(50), batches::add);

    @AfterEach
    void tearDown() {
        debouncer.shutdown();
    }

    @Test
    void fasstSchnelleAenderungenZuEinerLadungZusammen() {
        debouncer.add(Path.of("a.md"));
        debouncer.add(Path.of("b.md"));
        debouncer.add(Path.of("a.md"));

        await().during(Duration.ofMillis(200)).atMost(Duration.ofSeconds(2))
                .until(() -> batches.size() == 1);
        assertThat(batches.getFirst().files())
                .containsExactlyInAnyOrder(Path.of("a.md"), Path.of("b.md"));
        assertThat(batches.getFirst().fullReload()).isFalse();
    }

    @Test
    void ueberlaufWirdWeitergegeben() {
        debouncer.add(Path.of("a.md"));
        debouncer.requestFullReload();

        await().atMost(Duration.ofSeconds(2)).until(() -> batches.size() == 1);
        assertThat(batches.getFirst().fullReload()).isTrue();
    }

    @Test
    void nachEinerPauseKommtEineNeueLadung() {
        debouncer.add(Path.of("a.md"));
        await().atMost(Duration.ofSeconds(2)).until(() -> batches.size() == 1);

        debouncer.add(Path.of("b.md"));
        await().atMost(Duration.ofSeconds(2)).until(() -> batches.size() == 2);

        assertThat(batches.get(1).files()).containsExactly(Path.of("b.md"));
    }

    @Test
    void eineExceptionStopptDenDebouncerNicht() {
        AtomicBoolean first = new AtomicBoolean(true);
        ChangeDebouncer failing = new ChangeDebouncer(Duration.ofMillis(50), changes -> {
            if (first.getAndSet(false)) {
                throw new IllegalStateException("absichtlich");
            }
            batches.add(changes);
        });
        try {
            failing.add(Path.of("a.md"));
            await().atMost(Duration.ofSeconds(2)).until(() -> !first.get());

            failing.add(Path.of("b.md"));
            await().atMost(Duration.ofSeconds(2)).until(() -> batches.size() == 1);
        } finally {
            failing.shutdown();
        }
    }
}