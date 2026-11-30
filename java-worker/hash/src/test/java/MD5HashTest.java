import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import pl.dkkp.hash.MD5Hash;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class MD5HashTest {
    private final MD5Hash md5Hash = new MD5Hash();

    @ParameterizedTest(name = "RFC 1321: \"{0}\"")
    @CsvSource({
            "'', d41d8cd98f00b204e9800998ecf8427e",
            "'a', 0cc175b9c0f1b6a831c399e269772661",
            "'abc', 900150983cd24fb0d6963f7d28e17f72",
            "'message digest', f96b697d7cb7938d525a2f31aaf161d0",
            "'abcdefghijklmnopqrstuvwxyz', c3fcd3d76192e4007dfb496cca67e13b",
            "'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789', d174ab98d277d9f5a5611c2c9f419d9f",
            "'12345678901234567890123456789012345678901234567890123456789012345678901234567890', 57edf4a22be3c955ac49da2e2107b67a"
    })
    void shouldMatchRfc1321TestVectors(String input, String expectedHash) throws IOException {
        byte[] bytes = input.getBytes(StandardCharsets.UTF_8);

        String actual = md5Hash.hash(new ByteArrayInputStream(bytes));

        assertEquals(expectedHash, actual);
    }

    @ParameterizedTest(name = "Długość {0} bajtów")
    @ValueSource(ints = {0, 1, 54, 55, 56, 57, 63, 64, 65, 119, 120, 127, 128, 129, 65_536, 150_000})
    void shouldMatchJdkMessageDigestForBoundaryAndLargeSizes(int size) throws Exception {
        byte[] data = randomBytes(size, 42L + size);
        String expected = jdkMd5(data);

        String actual = md5Hash.hash(new ByteArrayInputStream(data));

        assertEquals(expected, actual);
    }

    @Test
    @DisplayName("Concurrency safety test")
    void shouldBeThreadSafeAcrossConcurrentCalls() throws Exception {
        int threads = 4;
        int tasks = 64;

        List<byte[]> inputs = new ArrayList<>(tasks);
        List<String> expectedHashes = new ArrayList<>(tasks);
        for (int i = 0; i < tasks; i++) {
            byte[] data = randomBytes(10_000 + i * 37, i);
            inputs.add(data);
            expectedHashes.add(jdkMd5(data));
        }

        try (ExecutorService executor = Executors.newFixedThreadPool(threads)) {
            List<Callable<String>> callables = new ArrayList<>(tasks);
            for (byte[] data : inputs) {
                callables.add(() -> md5Hash.hash(new ByteArrayInputStream(data)));
            }

            List<Future<String>> futures = executor.invokeAll(callables);
            for (int i = 0; i < tasks; i++) {
                assertEquals(expectedHashes.get(i), futures.get(i).get(), "Result for task " + i + " diverged");
            }
        }
    }

    private static byte[] randomBytes(int size, long seed) {
        byte[] data = new byte[size];
        new Random(seed).nextBytes(data);
        return data;
    }

    private static String jdkMd5(byte[] data) throws NoSuchAlgorithmException {
        byte[] digest = MessageDigest.getInstance("MD5").digest(data);
        return HexFormat.of().formatHex(digest);
    }
}
