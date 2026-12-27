package pl.hashdedup.centralhub.hashing.dto;

import pl.hashdedup.centralhub.hashing.model.AlgorithmName;

import java.util.UUID;

public record HashTaskRequestDto(
    UUID jobId,
    AlgorithmName algorithm,
    UUID taskId,
    String filePath

) {
}