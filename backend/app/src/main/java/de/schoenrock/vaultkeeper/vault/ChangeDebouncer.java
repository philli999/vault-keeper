package de.schoenrock.vaultkeeper.vault;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.time.Duration;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.function.Consumer;
import java.util.concurrent.TimeUnit;

@Component
class ChangeDebouncer {

    private static final Logger log = LoggerFactory.getLogger(ChangeDebouncer.class);

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(
            Thread.ofPlatform().name("vault-debounce").daemon().factory());
    private final Duration quietPeriod;
    private final Consumer<VaultChanges> target;

    private final Set<Path> pending = new HashSet<>();
    private boolean fullReload;
    private ScheduledFuture<?> scheduled;

    @Autowired
    ChangeDebouncer(VaultProperties properties, VaultService service) {
        this(properties.debounce(), service::apply);
    }

    ChangeDebouncer(Duration quietPeriod, Consumer<VaultChanges> target) {
        this.quietPeriod = quietPeriod;
        this.target = target;
    }

    synchronized void add(Path file) {
        pending.add(file);
        reschedule();
    }

    synchronized void requestFullReload() {
        fullReload = true;
        reschedule();
    }

    private void reschedule() {
        if (scheduled != null) {
            scheduled.cancel(false);
        }
        scheduled = scheduler.schedule(this::flush, quietPeriod.toMillis(), TimeUnit.MILLISECONDS);
    }

    private void flush() {
        VaultChanges changes;
        synchronized (this) {
            changes = new VaultChanges(pending, fullReload);
            pending.clear();
            fullReload = false;
        }
        try {
            target.accept(changes);
        } catch (RuntimeException e) {
            log.error("Änderungen am Vault konnten nicht übernommen werden", e);
        }
    }

    @PreDestroy
    void shutdown() {
        scheduler.shutdownNow();
    }
}
