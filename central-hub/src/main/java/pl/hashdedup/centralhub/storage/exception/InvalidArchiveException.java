package pl.hashdedup.centralhub.storage.exception;

public class InvalidArchiveException extends RuntimeException {
    public InvalidArchiveException(String message) {
        super(message);
    }
}
