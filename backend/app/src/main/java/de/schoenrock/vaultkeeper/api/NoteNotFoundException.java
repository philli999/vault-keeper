package de.schoenrock.vaultkeeper.api;

public class NoteNotFoundException extends RuntimeException {

    private final String path;

    public NoteNotFoundException(String path) {
        super("Keine Notiz unter " + path);
        this.path = path;
    }

    public String path() {
        return path;
    }
}
