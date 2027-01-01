package de.schoenrock.vaultkeeper.area;

import java.util.List;

/** Ein Bereich, wie ihn das Frontend sieht: ohne Filter, der ist ein Detail des Backends. */
public record AreaView(String key, AreaGroup group, String label, String icon,
                       String category, List<Column> columns, long count) {

    static AreaView of(Area area, long count) {
        return new AreaView(area.key(), area.group(), area.label(), area.icon(),
                area.category(), area.columns(), count);
    }
}