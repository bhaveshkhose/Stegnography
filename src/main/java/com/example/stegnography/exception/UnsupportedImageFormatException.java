package com.example.stegnography.exception;

/**
 * Thrown when an uploaded image has a valid container or stream but uses an unsupported format.
 */
public class UnsupportedImageFormatException extends RuntimeException {

    public UnsupportedImageFormatException(String message) {
        super(message);
    }
}
