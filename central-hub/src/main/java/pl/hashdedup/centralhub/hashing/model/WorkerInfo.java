package pl.hashdedup.centralhub.hashing.model;

public record WorkerInfo(
        String workerId,
        WorkerLanguage language
) {}
