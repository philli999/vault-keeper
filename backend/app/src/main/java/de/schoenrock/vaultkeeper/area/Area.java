package de.schoenrock.vaultkeeper.area;

import java.util.List;

public record Area(String key, AreaGroup group, String label, String icon,
                   String category, AreaFilter filter, List<Column> columns) {
}
