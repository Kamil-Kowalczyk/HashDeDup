package pl.hashdedup.centralhub.storage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import pl.hashdedup.centralhub.storage.exception.InvalidArchiveException;
import pl.hashdedup.centralhub.storage.exception.StorageException;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@Service
public class FileStorageService {
    private final Path baseDir;
    private final long maxArchiveFileCount;
    private final long maxUnzippedArchiveSizeMb;
    private static final Logger logger = LoggerFactory.getLogger(FileStorageService.class);
    static final long MB = 1024L * 1024L;

    public FileStorageService(FileStorageProperties properties) {
        baseDir = Path.of(properties.filesDir()).normalize();
        this.maxArchiveFileCount = properties.maxArchiveFileCount();
        this.maxUnzippedArchiveSizeMb = properties.maxUnzippedArchiveSizeMb();

        prepareStorage();
    }

    private void prepareStorage() {
        try {
            Files.createDirectories(baseDir);
        } catch (IOException e) {
            throw new StorageException("Cannot initialize storage directory: " + baseDir, e);
        }

        try(Stream<Path> entries = Files.list(baseDir)) {

            entries.forEach((path) -> {
                try {
                    deleteRecursively(path);
                } catch (IOException e) {
                    logger.error("The following directory could not be deleted: {}", path, e);
                }
            });

        } catch (IOException e) {
            logger.error("Storage cleanup has encountered a problem. Storage directory: {}", baseDir, e);
        }
    }

    private void deleteRecursively(Path path) throws IOException {
        try (Stream<Path> filesList = Files.walk(path);){
            for (Path filePath: filesList.sorted(Comparator.reverseOrder()).toList()) {
                try {
                    Files.delete(filePath);
                } catch (IOException e) {
                    logger.error("Deletion of the following path has failed: {}", filePath, e);
                }
            }
        }
    }

    public List<StoredFile> createJobDirectory(InputStream inputStream, UUID jobId) {
        List<StoredFile> files = new ArrayList<>();
        Path jobDir = baseDir.resolve(jobId.toString());
        try {
            Files.createDirectory(jobDir);
        } catch (FileAlreadyExistsException e) {
            throw new StorageException("The job directory already exists: " + jobDir, e);
        } catch (IOException e) {
            throw new StorageException("Failed to create job directory: " + jobDir, e);
        }


        try (ZipInputStream zipInputStream = new ZipInputStream(inputStream);) {
            ZipEntry entry;
            byte[] buffer = new byte[8192];
            long fileCount = 0;
            long totalBytes = 0;
            while ((entry = zipInputStream.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    zipInputStream.closeEntry();
                    continue;
                }

                fileCount++;

                if (fileCount > maxArchiveFileCount) {
                    throw new InvalidArchiveException("Number of files in the archive has exceeded the allowed limit. Limit: " + maxArchiveFileCount);
                }

                Path targetPath = jobDir.resolve(entry.getName()).normalize();
                if (!targetPath.startsWith(jobDir)) {
                    throw new InvalidArchiveException("Zip slip has been detected for the following entry: " + entry.getName());
                }

                Files.createDirectories(targetPath.getParent());
                long entryBytes = 0;
                try (OutputStream outputStream = Files.newOutputStream(targetPath)) {
                    int bytesRead;
                    while((bytesRead = zipInputStream.read(buffer)) != -1) {
                        entryBytes += bytesRead;
                        totalBytes += bytesRead;

                        if (totalBytes > maxUnzippedArchiveSizeMb * MB) {
                            throw new InvalidArchiveException("The archive has exceeded the allowed limit. Maximum size in Mb: " + maxUnzippedArchiveSizeMb);
                        }

                        outputStream.write(buffer, 0, bytesRead);
                    }
                    zipInputStream.closeEntry();

                    Path relativePath = baseDir.relativize(targetPath);
                    StoredFile createdFile = new StoredFile(relativePath.toString().replace('\\', '/'),entryBytes);
                    files.add(createdFile);
                }

            }

            if (files.isEmpty()) {
                throw  new InvalidArchiveException("The archive was empty or invalid");
            }
        }  catch (InvalidArchiveException e) {
            deleteJobDirectory(jobId);
            throw e;
        } catch (IOException e) {
            deleteJobDirectory(jobId);
            throw new StorageException("The archive could not be extracted for jobId: " + jobId, e);
        }

        return files;
    }

    public void deleteJobDirectory(UUID jobId)  {
        Path jobFolderPath = baseDir.resolve(jobId.toString());

        if (Files.notExists(jobFolderPath)) {
            logger.debug("The job directory: {} for jobId: {} did not exist", jobFolderPath, jobId);
            return;
        }

        try {
            deleteRecursively(jobFolderPath);
        } catch (IOException e) {
            logger.error("The following job folder with jobId: {} could not be deleted. File path: {}", jobId, jobFolderPath, e);

        }

    }
}
