package pl.hashdedup.centralhub.hashing.dto;

import pl.hashdedup.centralhub.hashing.model.HashResult;
import pl.hashdedup.centralhub.hashing.model.HashTaskMetrics;
import pl.hashdedup.centralhub.hashing.model.HashTaskStatus;
import pl.hashdedup.centralhub.hashing.model.WorkerInfo;

import java.util.UUID;

public record HashTaskResponseDto(
        UUID jobId,
        UUID taskId,
        HashTaskStatus status,
        WorkerInfo  workerInfo,
        HashResult result,
        HashTaskMetrics metrics,
        String errorMessage
) {
}