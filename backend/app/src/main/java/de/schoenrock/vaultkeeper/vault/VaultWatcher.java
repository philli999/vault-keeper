package de.schoenrock.vaultkeeper.vault;

import de.schoenrock.vaultkeeper.parser.VaultReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.ClosedWatchServiceException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static java.nio.file.StandardWatchEventKinds.ENTRY_CREATE;
import static java.nio.file.StandardWatchEventKinds.ENTRY_DELETE;
import static java.nio.file.StandardWatchEventKinds.ENTRY_MODIFY;
import static java.nio.file.StandardWatchEventKinds.OVERFLOW;

@Component
@ConditionalOnProperty(name = "vaultkeeper.vault.watch", havingValue = "true", matchIfMissing = true)
class VaultWatcher implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(VaultWatcher.class);

    private final Path root;
    private final VaultReader reader;
    private final ChangeDebouncer debouncer;
    private final Map<WatchKey, Path> dirs = new ConcurrentHashMap<>();
    private WatchService watchService;
    private volatile boolean running;

    VaultWatcher(VaultProperties properties, VaultReader reader, ChangeDebouncer debouncer) {
        this.root = properties.vaultPath().toAbsolutePath().normalize();
        this.reader = reader;
        this.debouncer = debouncer;
    }

    @Override
    public void start() {
        try {
            watchService = root.getFileSystem().newWatchService();
            registerTree(root, false);
        } catch (IOException e) {
            throw new UncheckedIOException("Vault kann nicht beobachtet werden: " + root, e);
        }
        running = true;
        Thread.ofPlatform().name("vault-watcher").daemon().start(this::loop);
        log.info("Beobachte {} Ordner in {}", dirs.size(), root);
    }

    @Override
    public void stop() {
        running = false;
        try {
            watchService.close();
        } catch (IOException e) {
            log.warn("WatchService ließ sich nicht schließen", e);
        }
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    private void loop() {
        try {
            while (true) {
                WatchKey key = watchService.take();
                Path dir = dirs.get(key);
                for (WatchEvent<?> event : key.pollEvents()) {
                    try {
                        handle(dir, event);
                    } catch (IOException e) {
                        log.warn("Ereignis in {} konnte nicht verarbeitet werden", dir, e);
                    }
                }

                if (!key.reset()) {
                    dirs.remove(key);
                    debouncer.requestFullReload();
                }
            }
        } catch (ClosedWatchServiceException | InterruptedException e) {
            // stop() hat den WatchService geschlossen, die Schleife endet hier
        }
    }

    private void registerTree(Path start, boolean reportNotes) throws IOException {
        Files.walkFileTree(start, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                if (reader.isIgnored(root, dir)) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                WatchKey key = dir.register(watchService, ENTRY_CREATE, ENTRY_MODIFY, ENTRY_DELETE);
                dirs.put(key, dir);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                if (reportNotes && reader.isNote(root, file)) {
                    debouncer.add(file);
                }
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private void handle(Path dir, WatchEvent<?> event) throws IOException {
        if (event.kind() == OVERFLOW) {
            debouncer.requestFullReload();
            return;
        }
        Path path = dir.resolve((Path) event.context());

        if (event.kind() == ENTRY_CREATE && Files.isDirectory(path)) {
            registerTree(path, true);
        } else if (event.kind() == ENTRY_DELETE && dirs.containsValue(path)) {
            debouncer.requestFullReload();
        } else if (reader.isNote(root, path)) {
            debouncer.add(path);
        }
    }

}