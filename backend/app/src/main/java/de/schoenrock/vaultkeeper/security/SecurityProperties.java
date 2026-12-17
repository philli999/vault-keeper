package de.schoenrock.vaultkeeper.security;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "vaultkeeper.security")
public record SecurityProperties(@NotBlank String dmUsername, @NotBlank String dmPassword) {
}
