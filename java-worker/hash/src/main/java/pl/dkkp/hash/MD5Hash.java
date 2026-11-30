package pl.dkkp.hash;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;

public class MD5Hash implements HashingStrategy {

    private static final int[] R = {
            7, 12, 17, 22,  7, 12, 17, 22,  7, 12, 17, 22,  7, 12, 17, 22,
            5,  9, 14, 20,  5,  9, 14, 20,  5,  9, 14, 20,  5,  9, 14, 20,
            4, 11, 16, 23,  4, 11, 16, 23,  4, 11, 16, 23,  4, 11, 16, 23,
            6, 10, 15, 21,  6, 10, 15, 21,  6, 10, 15, 21,  6, 10, 15, 21
    };

    private static final int[] K = new int[64];
    static {
        for (int i = 0; i < 64; i++) {
            K[i] = (int) (long) (Math.abs(Math.sin(i + 1)) * 4294967296.0);
        }
    }

    @Override
    public String hash(InputStream inputStream) throws IOException {
        int[] state = { 0x67452301, 0xefcdab89, 0x98badcfe, 0x10325476 };

        BufferedInputStream bufferedInputStream = new BufferedInputStream(inputStream, 1024 * 64);
        byte[] chunk = new byte[64];
        long totalBytes = 0;
        while (true) {
            int bytesRead = bufferedInputStream.readNBytes(chunk, 0, 64);
            totalBytes += bytesRead;
            if (bytesRead == 64) {
                processChunk(chunk, state);
            } else {
                chunk[bytesRead] = (byte) 0x80;
                for (int i = bytesRead + 1; i < 56; i++) {
                    chunk[i] = (byte) 0x00;
                }
                if (bytesRead >= 56) {
                    for (int i = bytesRead + 1; i < 64; i++) {
                        chunk[i] = (byte) 0x00;
                    }
                    processChunk(chunk, state);
                    for (int i = 0; i < 56; i++) {
                        chunk[i] = (byte) 0x00;
                    }
                }
                long totalBits= totalBytes * 8L;
                for (int i = 0; i < 8; i++) {
                    chunk[56 + i] = (byte) (totalBits >>> (8 * i));
                }
                processChunk(chunk, state);
                break;
            }
        }
        return String.format("%08x%08x%08x%08x",
                Integer.reverseBytes(state[0]),
                Integer.reverseBytes(state[1]),
                Integer.reverseBytes(state[2]),
                Integer.reverseBytes(state[3]));
    }

    private void processChunk(byte[] chunk, int[] state) {
        int[] words = new int[16];
        for (int j = 0; j < 16; j++) {
            words[j] = (chunk[4 * j] & 0xff) | (chunk[4 * j + 1] & 0xff) << 8 | (chunk[4 * j + 2] & 0xff) << 16 | (chunk[4 * j + 3] & 0xff) << 24;
        }
        int a = state[0];
        int b = state[1];
        int c = state[2];
        int d = state[3];
        for (int i = 0; i < 64; i++) {
            int wordIndex = getWordIndex(i);
            int newA = d;
            int newB = combine(a, b, c, d, words[wordIndex], i);
            int newC = b;
            int newD = c;

            a = newA;
            b = newB;
            c = newC;
            d = newD;
        }
        state[0] += a;
        state[1] += b;
        state[2] += c;
        state[3] += d;
    }

    private int combine(int a, int b, int c, int d, int inputWord, int i) {
        int sum = a + funcF(b, c, d, i) + inputWord;
        return redBox(sum, i, b);
    }

    private int funcF(int b, int c, int d, int i) {
        if (i < 16) {
            return (b & c) | ((~b) & d);
        } else if (i < 32) {
            return (d & b) | ((~d) & c);
        } else if (i < 48) {
            return b ^ c ^ d;
        } else {
            return c ^ (b | (~d));
        }
    }

    private int redBox(int input, int i, int b) {
        return Integer.rotateLeft(input + K[i], R[i]) + b;
    }

    private int getWordIndex(int i) {
        if (i < 16) {
            return i;
        } else if (i < 32) {
            return (5 * i + 1) % 16;
        } else if (i < 48) {
            return (3 * i + 5) % 16;
        } else {
            return (7 * i) % 16;
        }
    }
}
