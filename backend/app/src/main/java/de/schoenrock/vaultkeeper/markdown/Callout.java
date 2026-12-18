package de.schoenrock.vaultkeeper.markdown;

import org.commonmark.node.CustomBlock;

/** Knoten für ein Callout aus Obsidian oder eine Admonition; seine Kinder sind der Inhalt. */
class Callout extends CustomBlock {

    enum Fold { NONE, OPEN, CLOSED }

    final String type;
    final String title;
    final Fold fold;

    Callout(String type, String title, Fold fold) {
        this.type = type;
        this.title = title;
        this.fold = fold;
    }
}
