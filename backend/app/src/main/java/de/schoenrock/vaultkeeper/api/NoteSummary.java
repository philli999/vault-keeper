package de.schoenrock.vaultkeeper.api;

import java.util.Set;

public record NoteSummary(String path, String title, String category, Set<String> tags) {
}
