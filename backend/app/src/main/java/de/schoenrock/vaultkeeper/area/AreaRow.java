package de.schoenrock.vaultkeeper.area;

import java.util.Map;

public record AreaRow(String path, String title, Map<String, Object> values) {}