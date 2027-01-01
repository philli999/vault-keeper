package de.schoenrock.vaultkeeper.area;

public class AreaNotFoundException extends RuntimeException {

    private final String key;

    public AreaNotFoundException(String key) {
        super("Kein Bereich " + key);
        this.key = key;
    }

    public String key() {
        return key;
    }
}
