package de.schoenrock.vaultkeeper.parser;

import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.MarkedYAMLException;
import org.yaml.snakeyaml.error.YAMLException;

import java.util.*;

public class NoteParser {

    /** Kategorien laut README des Demo-Vaults. */
    private static final Set<String> KNOWN_CATEGORIES =
            Set.of("npc", "monster", "location", "faction", "session", "item");

    /** Byte Order Mark, den manche Windows-Editoren an den Dateianfang schreiben. */
    private static final String BOM = "﻿";

    public ParsedNote parse(String path, String content) {
        if (content.startsWith(BOM)) {
            content = content.substring(BOM.length());
        }

        String title = titleFrom(path);
        List<String> contentList = content.lines().toList();
        boolean hasFrontmatter = false;
        String frontmatterText = "";
        Map<String, Object> frontmatter = new LinkedHashMap<>();
        String body = String.join("\n", contentList);
        List<ParseIssue> issues = new ArrayList<>();

        if (!contentList.isEmpty() && contentList.getFirst().equals("---")) {
            for (int i = 1; i < contentList.size(); i++) {
                if (contentList.get(i).equals("---")) {
                    hasFrontmatter = true;
                    frontmatterText = String.join("\n", contentList.subList(1, i));
                    body = String.join("\n", contentList.subList(i + 1, contentList.size()));
                    break;
                }
            }
        }

        boolean yamlValid = true;
        if (!frontmatterText.isBlank()) {
            var yaml = new Yaml(new SafeConstructor(new LoaderOptions()));
            Object data;
            try {
                data = yaml.load(frontmatterText);
            } catch (YAMLException e) {
                issues.add(new ParseIssue(Severity.ERROR, yamlErrorMessage(e)));
                yamlValid = false;
                data = null;
            }

            if (data instanceof Map<?, ?> map) {
                for (var entry : map.entrySet()) {
                    frontmatter.put(String.valueOf(entry.getKey()), entry.getValue());
                }
            } else if (data != null) {
                issues.add(new ParseIssue(Severity.WARNING, "Frontmatter enthält keine Felder"));
            }
        }

        String category = categoryFrom(frontmatter, hasFrontmatter && yamlValid, issues);

        return new ParsedNote(path, title, category, frontmatter, body,
                List.of(), List.of(), Set.of(), List.of(), issues);
    }

    private String titleFrom(String path) {
        String fileName = path.substring(path.lastIndexOf('/') + 1);
        return fileName.endsWith(".md")
                ? fileName.substring(0, fileName.length() - ".md".length())
                : fileName;
    }

    /**
     * Liest die Kategorie. Warnungen gibt es nur, wenn eine gültige Frontmatter da ist:
     * Notizen ganz ohne Frontmatter sind erlaubt, bei kaputtem YAML gibt es schon einen Fehler.
     */
    private String categoryFrom(Map<String, Object> frontmatter, boolean checkCategory, List<ParseIssue> issues) {
        Object value = frontmatter.get("category");
        String category = value instanceof String s ? s : null;

        if (checkCategory) {
            if (category == null) {
                issues.add(new ParseIssue(Severity.WARNING, "Feld category fehlt oder ist kein Text"));
            } else if (!KNOWN_CATEGORIES.contains(category)) {
                issues.add(new ParseIssue(Severity.WARNING, "Unbekannte Kategorie: " + category));
            }
        }
        return category;
    }

    /** Kurze Meldung mit der Zeilennummer, wie sie in Obsidian zu sehen ist. */
    private String yamlErrorMessage(YAMLException e) {
        if (e instanceof MarkedYAMLException m && m.getProblemMark() != null) {
            // getLine() zählt ab 0 im Frontmatter-Text, davor steht in der Datei noch die Zeile ---
            int lineInFile = m.getProblemMark().getLine() + 2;
            return "YAML ungültig in Zeile " + lineInFile;
        }
        return "YAML ungültig";
    }
}
