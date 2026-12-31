package pl.hashdedup.centralhub;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import pl.hashdedup.centralhub.storage.FileStorageProperties;

@SpringBootApplication
@EnableConfigurationProperties(FileStorageProperties.class)
public class CentralHubApplication {

	public static void main(String[] args) {
		SpringApplication.run(CentralHubApplication.class, args);
	}

}
