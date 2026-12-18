package de.schoenrock.vaultkeeper.vault;

import de.schoenrock.vaultkeeper.parser.VaultReader;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class AttachmentStore {

    static final Set<String> IMAGE_EXTENSIONS = Set.of("png", "jpg", "jpeg", "gif", "webp", "svg", "avif", "bmp");

    private final VaultReader reader;
    private final Path root;
    private volatile Map<String, Path> byName = Map.of();

    AttachmentStore(VaultReader reader, VaultProperties properties) {
        this.reader = reader;
        this.root = properties.vaultPath().toAbsolutePath().normalize();
    }

    public Optional<Path> find(String name) {
        String key = name.substring(name.lastIndexOf('/') + 1).toLowerCase(Locale.ROOT);
        Path path = byName.get(key);
        if (path == null || !Files.isRegularFile(path)) {
            refresh();
            path = byName.get(key);
        }
        return Optional.ofNullable(path);
    }

    @EventListener(VaultLoadedEvent.class)
    public synchronized void refresh() {
        try (Stream<Path> files = Files.walk(root)) {
            byName = files
                    .filter(Files::isRegularFile)
                    .filter(f -> isImage(f.getFileName().toString()))
                    .filter(f -> !reader.isIgnored(root, f))
                    .sorted()
                    .collect(Collectors.toMap(
                            f -> f.getFileName().toString().toLowerCase(Locale.ROOT),
                            f -> f,
                            (first, second) -> first));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static boolean isImage(String name) {
        int dot = name.lastIndexOf('.');
        return dot >= 0 && IMAGE_EXTENSIONS.contains(name.substring(dot + 1).toLowerCase(Locale.ROOT));
    }
}
