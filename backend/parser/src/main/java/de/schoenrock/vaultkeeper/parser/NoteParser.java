package de.schoenrock.vaultkeeper.parser;

import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.MarkedYAMLException;
import org.yaml.snakeyaml.error.YAMLException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.Date;

public class NoteParser {

    /**
     * Kategorien laut README des Demo-Vaults, Abschnitt "Kategorien".
     */
    private static final Set<String> KNOWN_CATEGORIES = Set.of(
            "campaign", "session", "pc",                                  // Kampagnen
            "adventure", "chapter", "section",                            // Abenteuer
            "npc", "location", "faction", "deity",                        // Welt
            "monster", "item", "reward", "spell", "rule", "hazard",       // Kompendium
            "class", "subclass");

    private static final List<String> KIND = List.of("kind");

    private static final Map<String, List<String>> REQUIRED_FIELDS = Map.of(
            "session", List.of("campaign", "played_on"),
            "pc", List.of("campaign", "player"),
            "chapter", List.of("adventure"),
            "section", List.of("adventure", "chapter"),
            "location", KIND,
            "item", KIND,
            "reward", KIND,
            "spell", List.of("level", "school"));

    /**
     * Byte Order Mark, den manche Windows-Editoren an den Dateianfang schreiben.
     */
    private static final String BOM = "\uFEFF";

    private static final Pattern WIKILINK = Pattern.compile(
            "(?<embed>!)?\\[\\[(?<target>[^]|#]+)(?:#(?<heading>[^]|]+))?(?:\\|(?<display>[^]]+))?]]");

    private static final Pattern TAG = Pattern.compile(
            "(?<![\\p{L}\\p{N}_#/\\[])#(?<tag>[\\p{L}\\p{N}_/-]+)");

    /**
     * Zeichen, aus denen ein Tag bestehen darf, ohne die Raute.
     */
    private static final Pattern TAG_NAME = Pattern.compile("[\\p{L}\\p{N}_/-]+");

    private static final Pattern INLINE_CODE = Pattern.compile("`[^`]*`");

    /**
     * Felder, deren Werte Links sind, einzeln oder als Liste. {@code extends} gehört nicht dazu:
     * Es nennt ein Monster als Text, so wie Fantasy Statblocks es erwartet (E25).
     */
    private static final Set<String> LINK_FIELDS = Set.of(
            "location", "locations", "faction", "parent", "leader", "headquarters", "owner",
            "npcs", "campaign", "module", "items", "rewards",
            "adventure", "chapter", "based_on", "up", "prev", "next");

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
        boolean checkCategory = split.hasFrontmatter() && yaml.valid() && !isFolderNote(path, yaml.fields());
        String category = categoryFrom(yaml.fields(), checkCategory, issues);
        if (checkCategory) {
            checkRequiredFields(category, yaml.fields(), issues);
            checkStatblock(title, yaml.fields(), issues);
        }
        List<WikiLink> links = new ArrayList<>(frontmatterLinks(yaml.fields(), issues));
        CodeExtract code = separateCodeFromText(split.body());

        TextLinks scannedLinks = scanForLinks(code.textWithoutCode());
        links.addAll(scannedLinks.links());

        Set<String> tags = new LinkedHashSet<>(frontmatterTags(yaml.fields().get("tags"), issues));
        tags.addAll(textTags(code.textWithoutCode()));

        return new ParsedNote(path, title, category, yaml.fields(), split.body(),
                links, scannedLinks.embeds(), tags, code.codeBlocks(), issues);
    }

    private String titleFrom(String path) {
        String fileName = path.substring(path.lastIndexOf('/') + 1);
        return fileName.endsWith(".md")
                ? fileName.substring(0, fileName.length() - ".md".length())
                : fileName;
    }

    /**
     * Eine Ordnernotiz heißt wie ihr Ordner, etwa {@code Items/Items.md}, und hat kein
     * {@code category}. Sie ist ein Inhaltsverzeichnis und braucht keine Kategorie (E26).
     */
    private boolean isFolderNote(String path, Map<String, Object> fields) {
        int slash = path.lastIndexOf('/');
        if (slash < 0 || fields.containsKey("category")) {
            return false;
        }
        String folder = path.substring(path.lastIndexOf('/', slash - 1) + 1, slash);
        return folder.equals(titleFrom(path));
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
                fields.put(String.valueOf(entry.getKey()), normalize(entry.getValue()));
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
            WikiLink link = toWikiLink(m, null);   // null, weil der Link im Text steht
            if (m.group("embed") != null) {
                embeds.add(link.target());
            } else {
                links.putIfAbsent(link.target(), link);
            }
        }
        return new TextLinks(List.copyOf(links.values()), embeds);
    }

    /**
     * Liefert alle Links aus den Link-Feldern, Warnungen landen in issues.
     */
    private static List<WikiLink> frontmatterLinks(Map<String, Object> fields, List<ParseIssue> issues) {
        List<WikiLink> links = new ArrayList<>();

        for (var entry : fields.entrySet()) {
            if (!LINK_FIELDS.contains(entry.getKey())) {
                continue;
            }
            switch (entry.getValue()) {
                case null -> { }   // Feld ist leer
                case List<?> list -> {
                    for (Object element : list) {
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

                if (m.matches()) {
                    if (m.group("embed") != null) {
                        issues.add(new ParseIssue(Severity.WARNING, "Link in " + field + " ist ein Embed: " + s));
                    } else {
                        links.add(toWikiLink(m, field));
                    }

                } else {
                    issues.add(new ParseIssue(Severity.WARNING, "Feld " + field + " enthält keinen Link: " + s));
                }
            }
            case List<?> nested -> issues.add(new ParseIssue(Severity.WARNING,
                    "Link in " + field + " steht nicht in Anführungszeichen: " + nested));
            case null -> {
            }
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

    /**
     * Liefert die Tags aus dem Text. Links werden vorher entfernt, damit ein Anzeigetext
     * wie [[A|Team #rot]] keinen Tag erzeugt.
     */
    private static Set<String> textTags(String textWithoutCode) {
        String text = WIKILINK.matcher(textWithoutCode).replaceAll(" ");
        Set<String> tags = new LinkedHashSet<>();
        Matcher m = TAG.matcher(text);

        while (m.find()) {
            String tag = normalizeTag(m.group("tag"));
            if (tag != null) {   // z. B. #1 ist kein Tag
                tags.add(tag);
            }
        }
        return tags;
    }

    /**
     * Liefert die Tags aus dem Feld tags, Warnungen landen in issues.
     */
    private static Set<String> frontmatterTags(Object value, List<ParseIssue> issues) {
        Set<String> tags = new LinkedHashSet<>();
        switch (value) {
            case null -> { }
            case List<?> list -> {
                for (Object element : list) {
                    readTagValue(element, tags, issues);
                }
            }
            default -> readTagValue(value, tags, issues);
        }
        return tags;
    }

    private static void readTagValue(Object value, Set<String> tags, List<ParseIssue> issues) {
        String raw = switch (value) {
            case null -> null;
            case String s -> s;
            case Number n -> n.toString();     // tags: [2026] liefert eine Zahl
            default -> null;
        };
        if (raw == null) {
            if (value != null) {
                issues.add(new ParseIssue(Severity.WARNING, "Ungültiger Tag in der Frontmatter: " + value));
            }
            return;
        }
        String tag = normalizeTag(raw);
        if (tag == null) {
            issues.add(new ParseIssue(Severity.WARNING, "Ungültiger Tag in der Frontmatter: " + raw));
        } else {
            tags.add(tag);
        }
    }

    /**
     * Bereitet einen Tag auf: Leerzeichen und eine führende Raute entfernen, in Kleinbuchstaben
     * umwandeln. Liefert null, wenn es kein gültiger Tag ist: leer, mit ungültigen Zeichen
     * oder nur aus Ziffern.
     */
    private static String normalizeTag(String raw) {
        String tag = raw.strip();
        if (tag.startsWith("#")) {
            tag = tag.substring(1);
        }
        if (tag.isEmpty()
                || !TAG_NAME.matcher(tag).matches()
                || tag.chars().allMatch(Character::isDigit)) {
            return null;
        }
        return tag.toLowerCase(Locale.ROOT);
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

    private static Object normalize(Object value) {
        return switch (value) {
            case Date date -> {
                Instant instant = date.toInstant();
                LocalDate day = instant.atZone(ZoneOffset.UTC).toLocalDate();
                yield instant.equals(day.atStartOfDay(ZoneOffset.UTC).toInstant())
                        ? day.toString()                 // nur ein Tag: "2026-10-24"
                        : instant.toString();            // mit Uhrzeit: "2026-10-24T19:30:00Z"
            }
            case Map<?, ?> map -> {
                Map<String, Object> result = new LinkedHashMap<>();
                map.forEach((k, v) -> result.put(String.valueOf(k), normalize(v)));
                yield result;
            }
            case List<?> list -> list.stream().map(NoteParser::normalize).toList();
            case null, default -> value;
        };
    }

    /**
     * Meldet jedes Pflichtfeld der Kategorie, das fehlt oder leer ist.
     * Kategorien ohne Eintrag in REQUIRED_FIELDS haben keine Pflichtfelder.
     */
    private static void checkRequiredFields(String category, Map<String, Object> fields, List<ParseIssue> issues) {
        if (category == null) {
            return;                                    // dazu gibt es schon die Warnung aus categoryFrom
        }
        for (String field : REQUIRED_FIELDS.getOrDefault(category, List.of())) {
            if (isMissing(fields.get(field))) {
                issues.add(new ParseIssue(Severity.WARNING,
                        "Pflichtfeld " + field + " fehlt (" + category + ")"));
            }
        }
    }

    /**
     * Fehlend sind null, Text aus Leerzeichen und leere Listen. 0 und false sind gesetzte Werte.
     */
    private static boolean isMissing(Object value) {
        return switch (value) {
            case null -> true;
            case String s -> s.isBlank();
            case List<?> list -> list.isEmpty();
            default -> false;
        };
    }

    /**
     * Fantasy Statblocks legt eine Notiz mit statblock: true unter ihrem name ab. Passt name
     * nicht zur Notiz, finden der Codeblock und extends sie nicht (E16, E25).
     */
    private static void checkStatblock(String title, Map<String, Object> fields, List<ParseIssue> issues) {
        if (!Boolean.TRUE.equals(fields.get("statblock"))) {
            return;                                   // auch statblock: "[[Goblin]]" aus alten Notizen
        }

        String name = fields.get("name") == null ? "" : String.valueOf(fields.get("name")).strip();
        if (name.isEmpty()) {
            issues.add(new ParseIssue(Severity.WARNING, "statblock: true, aber name fehlt"));
            return;
        }

        Set<String> allowed = new HashSet<>();
        allowed.add(normalizeName(title));
        for (Object alias : asList(fields.get("aliases"))) {
            allowed.add(normalizeName(String.valueOf(alias)));
        }

        if (!allowed.contains(normalizeName(name))) {
            issues.add(new ParseIssue(Severity.WARNING,
                    "name " + name + " passt nicht zur Notiz " + title));
        }
    }

    private static String normalizeName(String s) {
        return s.strip().toLowerCase(Locale.ROOT);    // wie LinkResolver.key()
    }

    /** aliases kann fehlen, ein einzelner Wert oder eine Liste sein. */
    private static List<?> asList(Object value) {
        return switch (value) {
            case null -> List.of();
            case List<?> list -> list;
            default -> List.of(value);
        };
    }

}
