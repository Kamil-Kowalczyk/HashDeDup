package pl.hashdedup.centralhub.hashing;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import pl.hashdedup.centralhub.hashing.dto.HashTaskRequestDto;
import pl.hashdedup.centralhub.hashing.model.AlgorithmName;
import pl.hashdedup.centralhub.hashing.model.WorkerLanguage;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
public class HashTaskPublisherTest {
    @Mock
    private StringRedisTemplate redisTemplate;

    private ObjectMapper objectMapper;
    private HashTaskPublisher publisher;

    private static Stream<Arguments> provideChannels() {
        return Stream.of(
                Arguments.of("hash-java", WorkerLanguage.JAVA),
                Arguments.of("hash-go", WorkerLanguage.GO),
                Arguments.of("hash-csharp", WorkerLanguage.CSHARP)
        );
    }

    @BeforeEach
    void setFields() {
        objectMapper = new ObjectMapper();
        publisher = new HashTaskPublisher(
                redisTemplate,
                objectMapper,
                "hash-java",
                "hash-go",
                "hash-csharp"
        );
    }



    @ParameterizedTest
    @MethodSource("provideChannels")
    void shouldPublishTaskAsJsonToGivenChannel(String channel, WorkerLanguage language){
        UUID jobId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        HashTaskRequestDto request = new HashTaskRequestDto(
                jobId,
                AlgorithmName.SHA256,
                taskId,
                "/app/files/" + jobId + "/docs/report.pdf"
        );

        publisher.publish(language, request);

        /*
            allows to retrieve the argument passed during evoking the method for further validation
            (in our case the method is named convertAndSend)
         */
        ArgumentCaptor<String> jsonCaptor = ArgumentCaptor.forClass(String.class);

        verify(redisTemplate).convertAndSend(eq(channel), jsonCaptor.capture());
        JsonNode json = objectMapper.readTree(jsonCaptor.getValue());
        assertEquals(jobId.toString(), json.get("jobId").asString());
        assertEquals(taskId.toString(), json.get("taskId").asString());
        assertEquals("SHA256", json.get("algorithm").asString());
        assertEquals("/app/files/" + jobId + "/docs/report.pdf", json.get("filePath").asString());
    }

    @Test
    void shouldThrowWhenRequestIsNull() {
        assertThrows(NullPointerException.class, () -> {
            publisher.publish(WorkerLanguage.JAVA, null);
        });
    }

    @Test
    void shouldThrowWhenLanguageIsNull() {
        UUID jobId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        HashTaskRequestDto request = new HashTaskRequestDto(
                jobId,
                AlgorithmName.SHA256,
                taskId,
                "/app/files/" + jobId + "/docs/report.pdf"
        );

        assertThrows(NullPointerException.class, () -> {
            publisher.publish(null, request);
        });
    }

}
