package pl.hashdedup.centralhub.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.storage")
public record FileStorageProperties(
        String filesDir,
        long maxArchiveFileCount,
        long maxUnzippedArchiveSizeMb
) {
}
