package de.schoenrock.vaultkeeper.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "vaultkeeper.security")
public record SecurityProperties(String dmUsername, String dmPassword) {
}
