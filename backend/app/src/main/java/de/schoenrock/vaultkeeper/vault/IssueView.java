package de.schoenrock.vaultkeeper.vault;

import de.schoenrock.vaultkeeper.parser.Severity;

public record IssueView(String path, String title, Severity severity, String message) {
}
