package com.example.stegnography.exception;

/**
 * Thrown when an image does not contain a valid secure steganography payload
 * or when the payload cannot be opened with the supplied password.
 */
public class InvalidPayloadException extends RuntimeException {

    public InvalidPayloadException(String message) {
        super(message);
    }

    public InvalidPayloadException(String message, Throwable cause) {
        super(message, cause);
    }
}
