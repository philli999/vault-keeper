package de.schoenrock.vaultkeeper.info;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "vaultkeeper.info")
public record AppInfoProperties(String name, String version) {
}
