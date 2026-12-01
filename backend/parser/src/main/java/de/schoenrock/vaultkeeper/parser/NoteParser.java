package de.schoenrock.vaultkeeper.parser;

import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.MarkedYAMLException;
import org.yaml.snakeyaml.error.YAMLException;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class NoteParser {

    /**
     * Kategorien laut README des Demo-Vaults.
     */
    private static final Set<String> KNOWN_CATEGORIES =
            Set.of("npc", "monster", "location", "faction", "session", "item");

    /**
     * Byte Order Mark, den manche Windows-Editoren an den Dateianfang schreiben.
     */
    private static final String BOM = "\uFEFF";

    private static final Pattern WIKILINK = Pattern.compile(
            "(?<embed>!)?\\[\\[(?<target>[^]|#]+)(?:#(?<heading>[^]|]+))?(?:\\|(?<display>[^]]+))?]]");

    private static final Pattern INLINE_CODE = Pattern.compile("`[^`]*`");

    private static final Set<String> LINK_FIELDS = Set.of(
            "location", "faction", "parent", "leader", "headquarters",
            "owner", "statblock", "npcs", "locations");

    /**
     * Ergebnis des Abtrennens: Frontmatter-Text und restlicher Text der Notiz.
     */
    private record Split(boolean hasFrontmatter, String frontmatter, String body) {

        static Split withoutFrontmatter(String body) {
            return new Split(false, "", body);
        }
    }

    /**
     * Ergebnis des YAML-Lesens: die Felder und ob das YAML gültig war.
     */
    private record YamlResult(Map<String, Object> fields, boolean valid) {
    }

    private record TextLinks(List<WikiLink> links, List<String> embeds) {
    }

    private record CodeExtract(String textWithoutCode, List<CodeBlock> codeBlocks) {
    }

    public ParsedNote parse(String path, String content) {
        if (content.startsWith(BOM)) {
            content = content.substring(BOM.length());
        }

        List<ParseIssue> issues = new ArrayList<>();
        String title = titleFrom(path);
        Split split = split(content.lines().toList());
        YamlResult yaml = readYaml(split.frontmatter(), issues);
        String category = categoryFrom(yaml.fields(), split.hasFrontmatter() && yaml.valid(), issues);
        List<WikiLink> links = new ArrayList<>(frontmatterLinks(yaml.fields(), issues));
        CodeExtract code = separateCodeFromText(split.body());

        TextLinks scannedLinks = scanForLinks(code.textWithoutCode());
        links.addAll(scannedLinks.links());

        return new ParsedNote(path, title, category, yaml.fields(), split.body(),
                links, scannedLinks.embeds(), Set.of(), code.codeBlocks(), issues);
    }

    private String titleFrom(String path) {
        String fileName = path.substring(path.lastIndexOf('/') + 1);
        return fileName.endsWith(".md")
                ? fileName.substring(0, fileName.length() - ".md".length())
                : fileName;
    }

    /**
     * Trennt die Frontmatter ab. Sie beginnt mit der ersten Zeile "---" und endet
     * an der nächsten Zeile "---". Fehlt eine davon, ist alles Text.
     */
    private Split split(List<String> lines) {
        String all = String.join("\n", lines);
        if (lines.isEmpty() || !lines.getFirst().equals("---")) {
            return Split.withoutFrontmatter(all);
        }
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).equals("---")) {
                return new Split(true,
                        String.join("\n", lines.subList(1, i)),
                        String.join("\n", lines.subList(i + 1, lines.size())));
            }
        }
        return Split.withoutFrontmatter(all);
    }

    /**
     * Liest den Frontmatter-Text als YAML. Schlüssel werden in Text umgewandelt,
     * weil YAML auch Zahlen oder Wahrheitswerte als Schlüssel erlaubt.
     */
    private YamlResult readYaml(String text, List<ParseIssue> issues) {
        Map<String, Object> fields = new LinkedHashMap<>();
        if (text.isBlank()) {
            return new YamlResult(fields, true);
        }

        Object data;
        try {
            // Yaml ist nicht threadsicher, deshalb ein neues Objekt pro Aufruf
            data = new Yaml(new SafeConstructor(new LoaderOptions())).load(text);
        } catch (YAMLException e) {
            issues.add(new ParseIssue(Severity.ERROR, yamlErrorMessage(e)));
            return new YamlResult(fields, false);
        }

        if (data instanceof Map<?, ?> map) {
            for (var entry : map.entrySet()) {
                fields.put(String.valueOf(entry.getKey()), entry.getValue());
            }
        } else if (data != null) {
            issues.add(new ParseIssue(Severity.WARNING, "Frontmatter enthält keine Felder"));
        }
        return new YamlResult(fields, true);
    }

    /**
     * Liest die Kategorie. Warnungen gibt es nur, wenn eine gültige Frontmatter da ist:
     * Notizen ganz ohne Frontmatter sind erlaubt, bei kaputtem YAML gibt es schon einen Fehler.
     */
    private String categoryFrom(Map<String, Object> frontmatter, boolean checkCategory, List<ParseIssue> issues) {
        String category = frontmatter.get("category") instanceof String s ? s : null;

        if (checkCategory) {
            if (category == null) {
                issues.add(new ParseIssue(Severity.WARNING, "Feld category fehlt oder ist kein Text"));
            } else if (!KNOWN_CATEGORIES.contains(category)) {
                issues.add(new ParseIssue(Severity.WARNING, "Unbekannte Kategorie: " + category));
            }
        }
        return category;
    }

    /**
     * Kurze Meldung mit der Zeilennummer, wie sie in Obsidian zu sehen ist.
     */
    private String yamlErrorMessage(YAMLException e) {
        if (e instanceof MarkedYAMLException m && m.getProblemMark() != null) {
            // getLine() zählt ab 0 im Frontmatter-Text, davor steht in der Datei noch die Zeile ---
            int lineInFile = m.getProblemMark().getLine() + 2;
            return "YAML ungültig in Zeile " + lineInFile;
        }
        return "YAML ungültig";
    }

    private TextLinks scanForLinks(String text) {
        Map<String, WikiLink> links = new LinkedHashMap<>();
        List<String> embeds = new ArrayList<>();

        Matcher m = WIKILINK.matcher(text);
        while (m.find()) {
            String target = m.group("target").trim();
            if (m.group("embed") != null) {
                embeds.add(target);
            } else {
                links.putIfAbsent(target, toWikiLink(m,null));          // null, weil der Link im Text steht
            }
        }
        return new TextLinks(List.copyOf(links.values()), embeds);
    }

    /** Liefert alle Links aus den Link-Feldern, Warnungen landen in issues. */
    private static List<WikiLink> frontmatterLinks(Map<String, Object> fields, List<ParseIssue> issues){
        List<WikiLink> links = new ArrayList<>();

        for (var entry : fields.entrySet()) {
            if (!LINK_FIELDS.contains(entry.getKey())) {
                continue;
            }
            switch (entry.getValue()) {
                case null -> { }                       // Feld fehlt oder ist leer
                case List<?> list -> {
                    for(Object element : list){
                        readLinkValue(element, entry.getKey(), links, issues);
                    }
                }
                default -> readLinkValue(entry.getValue(), entry.getKey(), links, issues);
            }


        }
        return links;
    }

    private static void readLinkValue(Object value, String field,
                                      List<WikiLink> links, List<ParseIssue> issues) {
        switch (value) {
            case String s -> {
                Matcher m = WIKILINK.matcher(s.strip());

                if(m.matches()){
                    if(m.group("embed") != null){
                        issues.add(new ParseIssue(Severity.WARNING,"Link in " + field + " ist ein Embed: " + s));
                    }
                    else{
                        links.add(toWikiLink(m,field));
                    }

                }
                else{
                    issues.add(new ParseIssue(Severity.WARNING,"Feld " + field + " enthält keinen Link: " + s));
                }
            }
            case List<?> nested -> issues.add(new ParseIssue(Severity.WARNING,
                    "Link in " + field + " steht nicht in Anführungszeichen: " + nested));
            case null -> { }
            default -> issues.add(new ParseIssue(Severity.WARNING,
                    "Feld " + field + " enthält keinen Link: " + value));
        }
    }

    private static WikiLink toWikiLink(Matcher m, String field) {
        return new WikiLink(
                m.group("target").strip(),
                blankToNull(m.group("heading")),
                blankToNull(m.group("display")),
                field);
    }

    private CodeExtract separateCodeFromText(String body) {
        List<String> textLines = new ArrayList<>();
        List<CodeBlock> codeBlocks = new ArrayList<>();

        String fence = null;              // null = wir sind im Text
        String language = null;
        List<String> codeLines = new ArrayList<>();

        for (String line : body.lines().toList()) {
            String trimmed = line.strip();
            if (fence == null) {
                String opening = fenceOf(trimmed);
                if (opening != null) {
                    fence = opening;
                    language = blankToNull(trimmed.substring(fence.length()));
                    codeLines.clear();
                } else {
                    textLines.add(line);
                }
            } else if (trimmed.startsWith(fence)) {
                codeBlocks.add(new CodeBlock(language, String.join("\n", codeLines)));
                fence = null;
            } else {
                codeLines.add(line);
            }
        }

        if (fence != null) {
            codeBlocks.add(new CodeBlock(language, String.join("\n", codeLines)));
        }
        String text = withoutInlineCode(String.join("\n", textLines));

        return new CodeExtract(text, codeBlocks);
    }

    private static String withoutInlineCode(String text) {
        return INLINE_CODE.matcher(text).replaceAll(" ");
    }

    /**
     * Liefert den Zaun, mit dem die Zeile beginnt, oder null.
     */
    private static String fenceOf(String trimmedLine) {
        if (trimmedLine.startsWith("```")) return "```";
        if (trimmedLine.startsWith("~~~")) return "~~~";
        return null;
    }

    /**
     * Entfernt Leerzeichen am Rand. null und Text, der nur aus Leerzeichen besteht, werden zu null.
     */
    private static String blankToNull(String s) {
        if (s == null) {
            return null;
        }
        String stripped = s.strip();
        return stripped.isEmpty() ? null : stripped;
    }

}
