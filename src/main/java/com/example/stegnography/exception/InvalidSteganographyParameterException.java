package com.example.stegnography.exception;

/**
 * Thrown when steganography parameters such as LSB bit depth or algorithm are invalid.
 */
public class InvalidSteganographyParameterException extends RuntimeException {

    public InvalidSteganographyParameterException(String message) {
        super(message);
    }
}
