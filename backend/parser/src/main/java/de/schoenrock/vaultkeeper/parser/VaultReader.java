package de.schoenrock.vaultkeeper.parser;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.MalformedInputException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

public class VaultReader {
    private final NoteParser parser = new NoteParser();

    private final Set<String> ignoredFolders;

    public VaultReader(Set<String> ignoredFolders) {
        this.ignoredFolders = Set.copyOf(ignoredFolders);
    }

    public List<ParsedNote> read(Path vaultRoot) throws IOException {
        try (Stream<Path> paths = Files.walk(vaultRoot)) {
            return paths
                    .filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().endsWith(".md"))
                    .filter(p -> !isIgnored(vaultRoot.relativize(p)))
                    .map(p -> readNote(vaultRoot, p))
                    .sorted(Comparator.comparing(ParsedNote::path))
                    .toList();
        }
    }

    private boolean isIgnored(Path relative) {
        for (Path part : relative) {
            String name = part.toString();
            if (name.equals(".obsidian") || ignoredFolders.contains(name)) {
                return true;
            }
        }
        return false;
    }

    private ParsedNote readNote(Path vaultRoot, Path file) {
        String relativePath = vaultRoot.relativize(file).toString().replace("\\", "/");
        try {
            String content = Files.readString(file, StandardCharsets.UTF_8);
            return parser.parse(relativePath, content);
        } catch (MalformedInputException e) {
            return parser.parse(relativePath, "").withIssue(new ParseIssue(Severity.ERROR, "Notiz ist nicht mit UTF-8 formatiert"));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }


}
