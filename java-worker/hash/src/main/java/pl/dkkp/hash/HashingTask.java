package pl.dkkp.hash;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.lettuce.core.api.async.RedisAsyncCommands;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.Map;

public class HashingTask implements Runnable {
    private final Map<HashAlgorithm, HashingStrategy> strategies;
    private final Logger log = LoggerFactory.getLogger(HashingTask.class);
    private final ObjectMapper objectMapper;
    private final String rawRequest;
    private final RedisAsyncCommands<String, String> redisAsyncCommands;
    private final String resultChannel;
    private final String filesDir;

    public HashingTask(String message, ObjectMapper objectMapper, RedisAsyncCommands<String, String> redisAsyncCommands, String resultChannel, String filesDir, Map<HashAlgorithm, HashingStrategy> strategies) {
        this.rawRequest = message;
        this.objectMapper = objectMapper;
        this.redisAsyncCommands = redisAsyncCommands;
        this.resultChannel = resultChannel;
        this.filesDir = filesDir;
        this.strategies = strategies;
    }

    @Override
    public void run() {
        try {
            HashRequestDTO request = objectMapper.readValue(rawRequest, HashRequestDTO.class);
            log.info("Received hash request {}", request);
            if (!strategies.containsKey(request.hashAlgorithm())) {
                return;
            }
            try {
                Path path = Paths.get(filesDir, request.fileName());
                try (InputStream inputStream = Files.newInputStream(path)) {
                    long start = Instant.now().toEpochMilli();
                    String result = strategies.get(request.hashAlgorithm()).hash(inputStream);
                    long end = Instant.now().toEpochMilli();
                    long timeProcessing = end - start;
                    log.info("Hash request with id {} end, result {} in time {}ms", request.taskId(), result, timeProcessing);
                } catch (IOException e) {
                    log.error("Exception while creating input stream", e);
                    redisAsyncCommands.publish(resultChannel, "IO error task id " + request.taskId());
                }
            } catch (Exception e) {
                log.error("Path read error", e);
                redisAsyncCommands.publish(resultChannel, "Failed to read file for taks id " + request.taskId());
            }
        } catch (JsonMappingException e) {
            throw new RuntimeException(e);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }
}
