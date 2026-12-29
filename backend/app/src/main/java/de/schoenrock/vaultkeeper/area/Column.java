package de.schoenrock.vaultkeeper.area;

public record Column(String field, String label, ColumnType type, boolean filterable) {}
