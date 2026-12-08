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
                    .filter(p -> isNote(vaultRoot, p))
                    .map(p -> readNote(vaultRoot, p))
                    .sorted(Comparator.comparing(ParsedNote::path))
                    .toList();
        }
    }

    public boolean isIgnored(Path vaultRoot, Path path) {
        Path relative = vaultRoot.relativize(path);
        for (Path part : relative) {
            String name = part.toString();
            if (name.equals(".obsidian") || ignoredFolders.contains(name)) {
                return true;
            }
        }
        return false;
    }

    public boolean isNote(Path vaultRoot, Path file) {
        return file.getFileName().toString().endsWith(".md")
                && !isIgnored(vaultRoot, file);
    }

    public ParsedNote readNote(Path vaultRoot, Path file) {
        String relativePath = relativePath(vaultRoot, file);
        try {
            String content = Files.readString(file, StandardCharsets.UTF_8);
            return parser.parse(relativePath, content);
        } catch (MalformedInputException e) {
            return parser.parse(relativePath, "").withIssue(new ParseIssue(Severity.ERROR, "Notiz ist nicht mit UTF-8 formatiert"));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public String relativePath(Path vaultRoot, Path file){
        return vaultRoot.relativize(file).toString().replace("\\", "/");
    }


}
