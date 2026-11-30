package pl.dkkp.hash;

import java.io.IOException;
import java.io.InputStream;

@FunctionalInterface
public interface HashingStrategy {
    String hash(InputStream inputStream) throws IOException;
}
