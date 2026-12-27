package pl.hashdedup.centralhub.hashing;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Service;
import pl.hashdedup.centralhub.hashing.dto.HashTaskResponseDto;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;

@Service
public class HashTaskResultListener implements MessageListener {
    ObjectMapper objectMapper;
    ApplicationEventPublisher eventPublisher;
    Logger logger = LoggerFactory.getLogger(HashTaskResultListener.class);

    HashTaskResultListener(ObjectMapper objectMapper, ApplicationEventPublisher eventPublisher) {
        this.objectMapper = objectMapper;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public void onMessage(Message message, byte @Nullable [] pattern) {
        String rawJson = new String(message.getBody(), StandardCharsets.UTF_8);
        try {
            HashTaskResponseDto response = objectMapper.readValue(rawJson, HashTaskResponseDto.class);
            logger.info("Retrieved a response for task with jobId: {} and taskId: {} from: {}", response.jobId(), response.taskId(), response.workerInfo().workerId());

            //todo: handling the retrieved responses
            eventPublisher.publishEvent(response);
        } catch (JacksonException e) {
            logger.error("There was an error while trying to parse the following json response from Redis: {}", rawJson, e);
        }
    }
}
