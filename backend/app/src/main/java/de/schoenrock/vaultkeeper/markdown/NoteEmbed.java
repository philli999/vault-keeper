package de.schoenrock.vaultkeeper.markdown;

import org.commonmark.node.CustomBlock;

/** Knoten für eine eingebettete Notiz; seine Kinder sind deren Inhalt. */
class NoteEmbed extends CustomBlock {

    final String path;
    final String title;
    final String heading;

    NoteEmbed(String path, String title, String heading) {
        this.path = path;
        this.title = title;
        this.heading = heading;
    }
}
