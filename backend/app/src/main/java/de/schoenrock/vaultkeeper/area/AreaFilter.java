package de.schoenrock.vaultkeeper.area;

import de.schoenrock.vaultkeeper.parser.FrontmatterValues;

import java.util.Map;

public sealed interface AreaFilter {

    record All() implements AreaFilter {}
    record HasField(String field) implements AreaFilter {}
    record MissingField(String field) implements AreaFilter {}
    record FieldEquals(String field, String value) implements AreaFilter {}

    default boolean matches(Map<String, Object> frontmatter) {
        return switch (this) {
            case All a -> true;
            case HasField(String field) -> !FrontmatterValues.isMissing(frontmatter.get(field));
            case MissingField(String field) -> FrontmatterValues.isMissing(frontmatter.get(field));
            case FieldEquals(String field, String value) -> value.equals(frontmatter.get(field));
        };
    }
}
