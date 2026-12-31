package pl.hashdedup.centralhub;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pl.hashdedup.centralhub.storage.FileStorageProperties;
import pl.hashdedup.centralhub.storage.FileStorageService;
import pl.hashdedup.centralhub.storage.StoredFile;
import pl.hashdedup.centralhub.storage.exception.InvalidArchiveException;
import pl.hashdedup.centralhub.storage.exception.StorageException;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

public class FileStorageServiceTest {
    @TempDir
    Path temporaryPath;

    @Nested
    class StoragePreparationTests {
        @Test
        void shouldCreateBaseDirectoryWhenNotPresent() {
            Path baseDirectoryPath = temporaryPath.resolve("baseDirectory");

            FileStorageProperties properties = new FileStorageProperties(
                    baseDirectoryPath.toString(),
                    100L,
                    100L
            );
            FileStorageService fileStorageService = new FileStorageService(properties);

            assertTrue(Files.exists(baseDirectoryPath));
            assertTrue(Files.isDirectory(baseDirectoryPath));
        }

        @Test
        void shouldEmptyTheBaseDirectoryOnStartup() throws IOException {
            Path baseDirectoryPath = temporaryPath.resolve("baseDirectory");

            Path[] paths = {
                    baseDirectoryPath.resolve("job1/sth/here/file.pdf"),
                    baseDirectoryPath.resolve("job2/different.txt"),
                    baseDirectoryPath.resolve("core.txt"),
            };

            for (Path path: paths) {
                Files.createDirectories(
                        path.getParent()
                );
                Files.createFile(path);
            }

            Files.createDirectory(baseDirectoryPath.resolve("job3"));


            FileStorageProperties properties = new FileStorageProperties(
                    baseDirectoryPath.toString(),
                    100L,
                    100L
            );

            new FileStorageService(properties);

            assertTrue(Files.isDirectory(baseDirectoryPath));
            try (Stream<Path> entries = Files.list(baseDirectoryPath)) {


                assertTrue(entries.findAny().isEmpty());
            }
        }

        @Test
        void shouldThrowWhenBaseDirectoryPathIsInvalid() throws IOException {
            Path baseDirectoryPath = temporaryPath.resolve("baseDirectory.txt");

            FileStorageProperties properties = new FileStorageProperties(
                    baseDirectoryPath.toString(),
                    100L,
                    100L
            );

            Files.createFile(baseDirectoryPath);

            assertThrows(StorageException.class, () -> {
                new FileStorageService(properties);
            });
        }
    }

    @Nested
    class JobDeletionTests {
        FileStorageService storageService;

        Path baseDirectoryPath;

        UUID populatedJobId;
        Path populatedJobDir;

        UUID preservedJobId;
        Path preservedJobDir;
        Path preservedJobFile;
        Path looseBaseFile;

        @BeforeEach
        void initializeStorage() throws IOException {
            baseDirectoryPath = temporaryPath.resolve("baseDirectory");

            FileStorageProperties properties = new FileStorageProperties(
                    baseDirectoryPath.toString(),
                    100L,
                    100L
            );

            storageService = new FileStorageService(properties);

            populatedJobId = UUID.randomUUID();
            populatedJobDir = baseDirectoryPath.resolve(populatedJobId.toString());
            Files.createDirectories(populatedJobDir.resolve("nested/deep/dir"));
            Files.createDirectories(populatedJobDir.resolve("empty-sub-dir"));
            Files.writeString(populatedJobDir.resolve("root-file.txt"), "root content");
            Files.writeString(populatedJobDir.resolve("nested/deep/dir/leaf.pdf"), "nested content");

            preservedJobId = UUID.randomUUID();
            preservedJobDir = baseDirectoryPath.resolve(preservedJobId.toString());
            Files.createDirectories(preservedJobDir);
            preservedJobFile = Files.writeString(preservedJobDir.resolve("keep.txt"), "do not delete");

            looseBaseFile = Files.writeString(baseDirectoryPath.resolve("loose.txt"), "base file");


        }

        @Test
        void shouldDeleteEmptyJobDirectory() throws IOException {
            UUID emptyJobId = UUID.randomUUID();
            Path emptyJobDir = baseDirectoryPath.resolve(emptyJobId.toString());
            Files.createDirectory(emptyJobDir);

            storageService.deleteJobDirectory(emptyJobId);

            assertTrue(Files.notExists(emptyJobDir));
            assertTrue(Files.exists(populatedJobDir));
            assertPreservedBaseStructureExists();
        }

        @Test
        void shouldDeleteNonEmptyJobDirectory() {
            storageService.deleteJobDirectory(populatedJobId);

            assertTrue(Files.notExists(populatedJobDir));
            assertPreservedBaseStructureExists();
        }

        @Test
        void shouldNotThrowWhenDeletingNonexistentJobDirectory() {
            UUID nonexistentJobId = UUID.randomUUID();

            assertDoesNotThrow(() -> storageService.deleteJobDirectory(nonexistentJobId));

            assertTrue(Files.exists(populatedJobDir));
            assertPreservedBaseStructureExists();
        }

        @Test
        void shouldNotThrowWhenDeletingSameJobDirectoryTwice() {
            assertDoesNotThrow(() -> {
                storageService.deleteJobDirectory(populatedJobId);
                storageService.deleteJobDirectory(populatedJobId);
            });

            assertTrue(Files.notExists(populatedJobDir));
            assertPreservedBaseStructureExists();
        }

        private void assertPreservedBaseStructureExists() {
            assertTrue(Files.isDirectory(baseDirectoryPath));
            assertTrue(Files.isDirectory(preservedJobDir));
            assertTrue(Files.exists(preservedJobFile));
            assertTrue(Files.exists(looseBaseFile));
        }
    }

    @Nested
    class JobCreationTests {
        private static final long MAX_FILE_COUNT = 3L;
        private static final long MAX_SIZE_MB = 1L;

        FileStorageService storageService;
        Path baseDirectoryPath;

        UUID preservedJobId;
        Path preservedJobDir;
        Path preservedJobFile;
        Path looseBaseFile;

        @BeforeEach
        void initializeStorage() throws IOException {
            baseDirectoryPath = temporaryPath.resolve("baseDirectory");

            FileStorageProperties properties = new FileStorageProperties(
                    baseDirectoryPath.toString(),
                    MAX_FILE_COUNT,
                    MAX_SIZE_MB
            );

            storageService = new FileStorageService(properties);
            
            preservedJobId = UUID.randomUUID();
            preservedJobDir = baseDirectoryPath.resolve(preservedJobId.toString());
            Files.createDirectories(preservedJobDir);
            preservedJobFile = Files.writeString(preservedJobDir.resolve("keep.txt"), "do not touch");

            looseBaseFile = Files.writeString(baseDirectoryPath.resolve("loose.txt"), "base file");
        }

        @Test
        void shouldCreateNewJobDirectory() throws IOException {
            UUID newJobId = UUID.randomUUID();
            Path newJobDir = baseDirectoryPath.resolve(newJobId.toString());

            String rootContent = "hello - root file";
            String nestedContent = "hello - nested file content";

            InputStream zipStream = createZip(
                    ZipTestEntry.dir("empty-dir/"),
                    ZipTestEntry.file("root.txt", rootContent),
                    ZipTestEntry.file("nested/sub/deep.txt", nestedContent)
            );

            List<StoredFile> storedFiles = storageService.createJobDirectory(zipStream, newJobId);

            assertTrue(Files.isDirectory(newJobDir));
            assertTrue(Files.notExists(newJobDir.resolve("empty-dir")));
            assertEquals(rootContent, Files.readString(newJobDir.resolve("root.txt")));
            assertEquals(nestedContent, Files.readString(newJobDir.resolve("nested/sub/deep.txt")));

            List<StoredFile> expectedFiles = List.of(
                    new StoredFile(newJobId + "/root.txt", rootContent.getBytes(StandardCharsets.UTF_8).length),
                    new StoredFile(newJobId + "/nested/sub/deep.txt", nestedContent.getBytes(StandardCharsets.UTF_8).length)
            );
            assertEquals(expectedFiles.size(), storedFiles.size());
            assertTrue(storedFiles.containsAll(expectedFiles));

            assertPreservedBaseStructureExists();
        }

        @Test
        void shouldThrowWhenCreatingExistentJobDirectory() throws IOException {
            try (InputStream zipStream = createZip(
                    ZipTestEntry.file("file.txt", "content")
            )) {

                assertThrows(StorageException.class,
                        () -> storageService.createJobDirectory(zipStream, preservedJobId));
            }
            assertPreservedBaseStructureExists();
            assertEquals("do not touch", Files.readString(preservedJobFile));
        }

        @Test
        void shouldThrowWhenBaseDirectoryDoesNotExist() throws IOException {
            try (Stream<Path> walk = Files.walk(baseDirectoryPath)) {
                for (Path path : walk.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(path);
                }
            }

            UUID newJobId = UUID.randomUUID();
           try ( InputStream zipStream = createZip(
                   ZipTestEntry.file("file.txt", "content")
           );) {

            assertThrows(StorageException.class,
                    () -> storageService.createJobDirectory(zipStream, newJobId));
            }
            assertTrue(Files.notExists(baseDirectoryPath));
        }

        @Test
        void shouldThrowWhenInputStreamEncounteredError() {
            UUID newJobId = UUID.randomUUID();
            Path newJobDir = baseDirectoryPath.resolve(newJobId.toString());

            InputStream failingInputStream = new InputStream() {
                @Override
                public int read() throws IOException {
                    throw new IOException("Simulated stream read error");
                }
            };

            assertThrows(StorageException.class,
                    () -> storageService.createJobDirectory(failingInputStream, newJobId));

            assertTrue(Files.notExists(newJobDir));
            assertPreservedBaseStructureExists();
        }

        @Test
        void shouldThrowWhenArchiveFileNumberIsExceeded() throws IOException {
            UUID newJobId = UUID.randomUUID();
            Path newJobDir = baseDirectoryPath.resolve(newJobId.toString());

            try (InputStream zipStream = createZip(
                    ZipTestEntry.file("file1.txt", "one"),
                    ZipTestEntry.file("nested/file2.txt", "two"),
                    ZipTestEntry.file("file3.txt", "three"),
                    ZipTestEntry.file("file4.txt", "four")
            )) {

                assertThrows(InvalidArchiveException.class,
                        () -> storageService.createJobDirectory(zipStream, newJobId));
            }

            assertTrue(Files.notExists(newJobDir));
            assertPreservedBaseStructureExists();
        }

        @Test
        void shouldThrowWhenArchiveFileSizeIsExceeded() throws IOException {
            UUID newJobId = UUID.randomUUID();
            Path newJobDir = baseDirectoryPath.resolve(newJobId.toString());

            byte[] oversizedContent = new byte[1024 * 1024 + 1];

            try (InputStream zipStream = createZip(
                    ZipTestEntry.file("small-valid-first.txt", "fits easily"),
                    ZipTestEntry.file("too-big.bin", oversizedContent)
            )) {

                assertThrows(InvalidArchiveException.class,
                        () -> storageService.createJobDirectory(zipStream, newJobId));
            }

            assertTrue(Files.notExists(newJobDir));
            assertPreservedBaseStructureExists();
        }

        @Test
        void shouldThrowWhenArchiveIsEmpty() throws IOException {
            UUID newJobId = UUID.randomUUID();
            Path newJobDir = baseDirectoryPath.resolve(newJobId.toString());

            try (InputStream emptyZipStream = createZip()) {

                assertThrows(InvalidArchiveException.class,
                        () -> storageService.createJobDirectory(emptyZipStream, newJobId));
            }

            assertTrue(Files.notExists(newJobDir));
            assertPreservedBaseStructureExists();
        }

        @Test
        void shouldThrowWhenZipSlipInArchiveIsDetected() throws IOException {
            UUID newJobId = UUID.randomUUID();
            Path newJobDir = baseDirectoryPath.resolve(newJobId.toString());

            try (InputStream zipStream = createZip(
                    ZipTestEntry.file("safe.txt", "safe content"),
                    ZipTestEntry.file("../../evil.txt", "malicious content")
            )) {

                assertThrows(InvalidArchiveException.class,
                        () -> storageService.createJobDirectory(zipStream, newJobId));
            }

            assertTrue(Files.notExists(newJobDir));
            assertTrue(Files.notExists(baseDirectoryPath.resolve("evil.txt")));
            assertTrue(Files.notExists(temporaryPath.resolve("evil.txt")));
            assertPreservedBaseStructureExists();
        }

        @Test
        void shouldThrowWhenArchiveIsInvalid() {
            UUID newJobId = UUID.randomUUID();
            Path newJobDir = baseDirectoryPath.resolve(newJobId.toString());

            InputStream notAZipStream = new ByteArrayInputStream(
                    "this is plain text, not a zip archive".getBytes(StandardCharsets.UTF_8)
            );

            assertThrows(InvalidArchiveException.class,
                    () -> storageService.createJobDirectory(notAZipStream, newJobId));

            assertTrue(Files.notExists(newJobDir));
            assertPreservedBaseStructureExists();
        }

        private void assertPreservedBaseStructureExists() {
            assertTrue(Files.isDirectory(baseDirectoryPath));
            assertTrue(Files.isDirectory(preservedJobDir));
            assertTrue(Files.exists(preservedJobFile));
            assertTrue(Files.exists(looseBaseFile));
        }

        private InputStream createZip(ZipTestEntry... entries) throws IOException {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            try (ZipOutputStream zos = new ZipOutputStream(baos)) {
                for (ZipTestEntry entry : entries) {
                    zos.putNextEntry(new ZipEntry(entry.name()));
                    if (!entry.directory()) {
                        zos.write(entry.content());
                    }
                    zos.closeEntry();
                }
            }
            return new ByteArrayInputStream(baos.toByteArray());
        }

        private record ZipTestEntry(String name, byte[] content, boolean directory) {
            static ZipTestEntry file(String name, String content) {
                return new ZipTestEntry(name, content.getBytes(StandardCharsets.UTF_8), false);
            }

            static ZipTestEntry file(String name, byte[] content) {
                return new ZipTestEntry(name, content, false);
            }

            static ZipTestEntry dir(String name) {
                String dirName = name.endsWith("/") ? name : name + "/";
                return new ZipTestEntry(dirName, new byte[0], true);
            }
        }
    }


}
