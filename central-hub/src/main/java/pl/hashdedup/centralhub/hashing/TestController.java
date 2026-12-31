package pl.hashdedup.centralhub.hashing;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.hashdedup.centralhub.hashing.dto.HashTaskRequestDto;
import pl.hashdedup.centralhub.hashing.model.AlgorithmName;
import pl.hashdedup.centralhub.hashing.model.WorkerLanguage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@RestController
@RequestMapping("/api/")
public class TestController {
    Logger logger = LoggerFactory.getLogger(TestController.class);
    private @Value("${app.storage.filesDir}") String directory;
    private HashTaskPublisher hashTaskPublisher;

    public TestController(HashTaskPublisher publisher) {
        hashTaskPublisher = publisher;
    }

    @PostMapping("place-task")
    public ResponseEntity<?> placeTask() throws IOException {
        UUID jobId = UUID.randomUUID();

        Path path = Path.of(directory).resolve(jobId.toString() + "/");
        logger.info(path.toString());

        if (!Files.exists(path)) {
            Files.createDirectories(path);
        }
        Path filePath = path.resolve("drozd.txt");
        logger.info(filePath.toString());
        Files.writeString(filePath, "'Thrush' means in Polish: 'drozd'");


        HashTaskRequestDto requestDto = new HashTaskRequestDto(
           jobId , AlgorithmName.MD5, UUID.randomUUID(), filePath.toString()
        );

        hashTaskPublisher.publish(WorkerLanguage.JAVA, requestDto);

        return ResponseEntity.ok(requestDto);
    }
}
