package de.schoenrock.vaultkeeper.markdown;

import java.util.Map;

/**
 * Eine Notiz, die in eine andere eingebettet wird.
 *
 * @param targets Ziele der Wikilinks dieser Notiz, kleingeschrieben, auf den Pfad der Zielnotiz
 */
public record EmbeddedNote(String path, String title, String body, Map<String, String> targets) {
}
