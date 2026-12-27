package pl.hashdedup.centralhub.hashing.model;

public record HashTaskMetrics(
        long startedAtMonotonicNs,
        long finishedAtMonotonicNs,
        long cpuTimeNs
) {}
