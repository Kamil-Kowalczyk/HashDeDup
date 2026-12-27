package pl.hashdedup.centralhub.hashing;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import pl.hashdedup.centralhub.hashing.dto.HashTaskResponseDto;
import pl.hashdedup.centralhub.hashing.model.HashTaskStatus;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.springframework.data.redis.connection.Message;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class HashTaskResultListenerTest {
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private HashTaskResultListener resultListener;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setFields() {
        objectMapper = new ObjectMapper();
        resultListener = new HashTaskResultListener(objectMapper, eventPublisher);
    }

    @Test
    void shouldParseValidJsonAndPublishEvent(){
        UUID jobId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();
        String rawJson = """
                {
                  "jobId": "%s",
                  "taskId": "%s",
                  "status": "ERROR",
                  "workerInfo": { "workerId": "worker-java-1", "language": "JAVA" },
                  "result": null,
                  "metrics": null,
                  "errorMessage": "File not found"
                }
                """.formatted(jobId, taskId);

        Message message = mock(Message.class);

        // when sets what the mocked class should do when getBody() is called
        when(message.getBody()).thenReturn(rawJson.getBytes(StandardCharsets.UTF_8));

        resultListener.onMessage(message, null);

        ArgumentCaptor<HashTaskResponseDto> captor = ArgumentCaptor.forClass(HashTaskResponseDto.class);
        verify(eventPublisher).publishEvent(captor.capture());

        HashTaskResponseDto published = captor.getValue();
        assertEquals(jobId, published.jobId());
        assertEquals(taskId, published.taskId());
        assertEquals(HashTaskStatus.ERROR, published.status());
        assertEquals("File not found", published.errorMessage());
    }

    @Test
    void shouldNotPublishEventWhenJsonIsInvalid() {
        String invalidJson = """
                {
                  "jobId": "not-uuid",
                  "taskId": "not-uuid",
                  "status": "FAILED",
                  "workerInfo": null,
                  "result": null,
                  "metrics": null,
                  "errorMessage": "File not found"
                }
                """;


        Message invalidMessage = mock(Message.class);
        when(invalidMessage.getBody()).thenReturn(invalidJson.getBytes(StandardCharsets.UTF_8));

        assertDoesNotThrow(() -> resultListener.onMessage(invalidMessage, null));
        verifyNoInteractions(eventPublisher);
    }
}
