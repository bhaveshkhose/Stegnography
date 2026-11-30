package com.example.stegnography.utility;

import com.example.stegnography.exception.InvalidImageException;

/**
 * Sanitizes uploaded filenames and protects against path traversal attacks.
 */
public final class FileNameSanitizer {

    private static final int MAX_FILENAME_LENGTH = 150;
    private static final String DEFAULT_FILENAME = "unnamed_image";

    private FileNameSanitizer() {
    }

    /**
     * Validates against path traversal and returns a safe base filename.
     */
    public static String sanitize(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            return DEFAULT_FILENAME;
        }

        if (originalFilename.indexOf('\0') >= 0) {
            throw new InvalidImageException("Invalid filename: null byte is not allowed");
        }

        if (originalFilename.contains("..")) {
            throw new InvalidImageException("Invalid filename: path traversal sequence is not allowed");
        }

        String normalized = originalFilename.replace('\\', '/');
        int lastSlash = normalized.lastIndexOf('/');
        String baseName = (lastSlash >= 0) ? normalized.substring(lastSlash + 1) : normalized;

        baseName = baseName.replaceAll("[^a-zA-Z0-9._-]", "_");
        baseName = baseName.replaceAll("^\\.+", "");

        if (baseName.isBlank()) {
            return DEFAULT_FILENAME;
        }

        if (baseName.length() > MAX_FILENAME_LENGTH) {
            int dotIndex = baseName.lastIndexOf('.');
            if (dotIndex > 0 && dotIndex < baseName.length() - 1) {
                String ext = baseName.substring(dotIndex);
                int maxStem = Math.max(1, MAX_FILENAME_LENGTH - ext.length());
                baseName = baseName.substring(0, Math.min(dotIndex, maxStem)) + ext;
            } else {
                baseName = baseName.substring(0, MAX_FILENAME_LENGTH);
            }
        }

        return baseName;
    }

    /**
     * Extracts the lowercase extension without the leading dot, or empty string if absent.
     */
    public static String extractExtension(String filename) {
        if (filename == null) {
            return "";
        }
        int dotIndex = filename.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == filename.length() - 1) {
            return "";
        }
        return filename.substring(dotIndex + 1);
    }
}
