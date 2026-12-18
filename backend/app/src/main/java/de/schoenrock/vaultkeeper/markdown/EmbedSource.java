package de.schoenrock.vaultkeeper.markdown;

import java.util.Optional;

/** Liefert zu einem eingebetteten Namen wie {@code ![[Kapitel 2]]} die Notiz, falls es sie gibt. */
@FunctionalInterface
public interface EmbedSource {

    Optional<EmbeddedNote> load(String target);

    EmbedSource NONE = target -> Optional.empty();
}
