package de.schoenrock.vaultkeeper.parser;

import java.util.List;

public final class FrontmatterValues {

    private FrontmatterValues() {
    }

    /** Fehlend sind null, Text aus Leerzeichen und leere Listen. 0 und false sind gesetzte Werte. */
    public static boolean isMissing(Object value) {
        return switch (value) {
            case null -> true;
            case String s -> s.isBlank();
            case List<?> list -> list.isEmpty();
            default -> false;
        };
    }
}