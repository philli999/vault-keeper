package de.schoenrock.vaultkeeper.area;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

import static de.schoenrock.vaultkeeper.area.AreaGroup.*;
import static de.schoenrock.vaultkeeper.area.ColumnType.*;

/**
 * Alle Bereiche der Oberfläche. Ein neuer Bereich ist ein Eintrag hier.
 * Spalten und Codes nach den Feldtabellen im README des Demo-Vaults.
 */
@Component
public class AreaCatalog {

    private static final AreaFilter ALL = new AreaFilter.All();

    private static final List<Area> AREAS = List.of(
            // Kampagnen
            new Area("campaigns", CAMPAIGNS, "Kampagnen", "flag", "campaign", ALL, List.of(
                    filter("status", "Status", CODE),
                    col("module", "Abenteuer", LINK))),

            // Kompendium
            new Area("spells", COMPENDIUM, "Zauber", "auto_fix_high", "spell", ALL, List.of(
                    filter("level", "Grad", NUMBER),
                    filter("school", "Schule", CODE),
                    col("casting_time", "Zeitaufwand", TEXT),
                    col("range", "Reichweite", TEXT),
                    filter("concentration", "Konzentration", BOOLEAN),
                    filter("ritual", "Ritual", BOOLEAN),
                    filter("classes", "Klassen", LIST))),
            new Area("items", COMPENDIUM, "Ausrüstung", "backpack", "item",
                    new AreaFilter.MissingField("rarity"), List.of(
                    filter("kind", "Art", CODE),
                    col("cost", "Preis (GM)", NUMBER),
                    col("weight", "Gewicht (Pfd.)", NUMBER))),
            new Area("items-magic", COMPENDIUM, "Magische Gegenstände", "diamond", "item",
                    new AreaFilter.HasField("rarity"), List.of(
                    filter("kind", "Art", CODE),
                    filter("rarity", "Seltenheit", CODE),
                    filter("attunement", "Einstimmung", BOOLEAN))),
            new Area("rewards", COMPENDIUM, "Besondere Belohnungen", "workspace_premium", "reward", ALL, List.of(
                    filter("kind", "Art", CODE),
                    filter("rarity", "Seltenheit", CODE),
                    col("prerequisite", "Voraussetzung", TEXT))),
            new Area("monsters", COMPENDIUM, "Monster", "pets", "monster", ALL, List.of(
                    filter("cr", "HG", CHALLENGE),
                    filter("type", "Typ", CODE),
                    filter("size", "Größe", CODE),
                    col("alignment", "Gesinnung", CODE),
                    filter("habitat", "Lebensraum", LIST),
                    col("source", "Quelle", TEXT))),
            new Area("rules", COMPENDIUM, "Regeln", "gavel", "rule", ALL, List.of(
                    filter("kind", "Art", TEXT))),
            new Area("conditions", COMPENDIUM, "Zustände", "healing", "rule",
                    new AreaFilter.FieldEquals("kind", "condition"), List.of()),
            new Area("classes", COMPENDIUM, "Klassen", "school", "class", ALL, List.of()),

            // Welt
            new Area("npcs", WORLD, "NPCs", "person", "npc", ALL, List.of(
                    col("species", "Volk", TEXT),
                    col("role", "Rolle", TEXT),
                    filter("status", "Status", CODE),
                    filter("attitude", "Haltung", CODE),
                    col("location", "Ort", LINK),
                    col("faction", "Fraktion", LINK))),
            new Area("locations", WORLD, "Orte", "castle", "location", ALL, List.of(
                    filter("kind", "Art", CODE),
                    col("parent", "Liegt in", LINK),
                    col("owner", "Besitzer", LINK))),
            new Area("factions", WORLD, "Fraktionen", "groups", "faction", ALL, List.of(
                    col("leader", "Anführer", LINK),
                    col("headquarters", "Sitz", LINK))),
            new Area("deities", WORLD, "Gottheiten", "light_mode", "deity", ALL, List.of(
                    filter("pantheon", "Pantheon", TEXT),
                    filter("domains", "Domänen", LIST),
                    col("alignment", "Gesinnung", CODE))),

            // Bibliothek
            new Area("adventures", LIBRARY, "Abenteuer", "map", "adventure", ALL, List.of(
                    col("level_range", "Stufen", TEXT),
                    filter("genre", "Genre", TEXT))));

    public List<Area> all() {
        return AREAS;
    }

    public Optional<Area> find(String key) {
        return AREAS.stream().filter(area -> area.key().equals(key)).findFirst();
    }

    private static Column col(String field, String label, ColumnType type) {
        return new Column(field, label, type, false);
    }

    private static Column filter(String field, String label, ColumnType type) {
        return new Column(field, label, type, true);
    }
}