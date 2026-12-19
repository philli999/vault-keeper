package de.schoenrock.vaultkeeper.security;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "vaultkeeper.security")
public record SecurityProperties(
        @NotBlank String dmUsername,
        @NotBlank
        @Pattern(regexp = "\\{[a-z0-9]+}.+",
                message = "muss mit einem Präfix wie {bcrypt} oder {noop} beginnen")
        String dmPassword) {

    private static final String BCRYPT = "{bcrypt}";
    private static final int BCRYPT_HASH_LENGTH = 60;

    @AssertTrue(message = "ein {bcrypt}-Hash muss nach dem Präfix genau 60 Zeichen lang sein; "
            + "fehlt ein Teil, wurde vermutlich ein $ von Docker Compose ersetzt")
    public boolean isBcryptHashComplete() {
        return dmPassword == null
                || !dmPassword.startsWith(BCRYPT)
                || dmPassword.length() == BCRYPT.length() + BCRYPT_HASH_LENGTH;
    }
}
