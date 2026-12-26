package dev.blaauwendraad.masker.json;

/**
 * Thrown when the {@link JsonMasker} cannot process the input: because it is invalid JSON, because it is nested too
 * deeply, or because it contains a key or value that is too long for the streaming API.
 *
 * <p>Not all invalid JSON is detected, so the absence of this exception does not mean that the input was valid.
 */
public class InvalidJsonException extends RuntimeException {
    public InvalidJsonException(String message, Throwable cause) {
        super(message, cause);
    }

    public InvalidJsonException(String message) {
        super(message);
    }
}
