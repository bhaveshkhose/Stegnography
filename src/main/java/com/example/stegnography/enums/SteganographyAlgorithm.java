package com.example.stegnography.enums;

import com.example.stegnography.exception.InvalidSteganographyParameterException;
import lombok.Getter;

import java.util.Locale;

/**
 * Supported steganography embedding/extraction algorithms.
 */
@Getter
public enum SteganographyAlgorithm {

    LSB("LSB", "Least Significant Bit embedding across RGB/grayscale channels");

    private final String code;
    private final String description;

    SteganographyAlgorithm(String code, String description) {
        this.code = code;
        this.description = description;
    }

    /**
     * Parses an algorithm name case-insensitively.
     */
    public static SteganographyAlgorithm fromString(String value) {
        if (value == null || value.isBlank()) {
            throw new InvalidSteganographyParameterException("Steganography algorithm must not be blank");
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        for (SteganographyAlgorithm algorithm : values()) {
            if (algorithm.code.equals(normalized) || algorithm.name().equals(normalized)) {
                return algorithm;
            }
        }
        throw new InvalidSteganographyParameterException(
                "Unsupported steganography algorithm '" + value + "'. Supported algorithms: LSB"
        );
    }
}
