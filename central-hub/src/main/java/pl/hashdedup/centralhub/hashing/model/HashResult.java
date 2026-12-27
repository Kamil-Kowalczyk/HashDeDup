package pl.hashdedup.centralhub.hashing.model;

public record HashResult(
        String filePath,
        String hash,
        long fileSizeBytes
) {}
