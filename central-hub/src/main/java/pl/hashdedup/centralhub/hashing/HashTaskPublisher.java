package pl.hashdedup.centralhub.hashing;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import pl.hashdedup.centralhub.hashing.dto.HashTaskRequestDto;
import pl.hashdedup.centralhub.hashing.model.WorkerLanguage;
import tools.jackson.databind.ObjectMapper;

import java.util.Objects;

@Service
public class HashTaskPublisher {
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final String javaChannel;
    private final String goChannel;
    private final String csharpChannel;
    private final Logger logger = LoggerFactory.getLogger(HashTaskPublisher.class);

    public HashTaskPublisher(
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper,
            @Value("${app.redis.channels.java}") String javaChannel,
            @Value("${app.redis.channels.go}") String goChannel,
            @Value("${app.redis.channels.csharp}") String csharpChannel) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.javaChannel = javaChannel;
        this.goChannel = goChannel;
        this.csharpChannel = csharpChannel;
    }

    public void publish(WorkerLanguage language, HashTaskRequestDto request) {
        Objects.requireNonNull(language, "Worker language was null");
        Objects.requireNonNull(request, "Request was null");

        String channel = switch (language) {
            case JAVA -> javaChannel;
            case GO -> goChannel;
            case CSHARP -> csharpChannel;
        };

        publish(channel, request);
    }

    private void publish(String channel, HashTaskRequestDto request) {
        String json = objectMapper.writeValueAsString(request);
        redisTemplate.convertAndSend(channel, json);
        logger.info("Published a task with jobId: {} and taskId: {} to: {}", request.jobId(), request.taskId(), channel);
    }
}
