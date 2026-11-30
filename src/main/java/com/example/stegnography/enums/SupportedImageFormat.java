package com.example.stegnography.enums;

import com.example.stegnography.exception.UnsupportedImageFormatException;
import lombok.Getter;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;

/**
 * Image formats supported by the steganography and analysis pipeline.
 */
@Getter
public enum SupportedImageFormat {

    PNG("PNG", "image/png", true, Set.of("png")),
    BMP("BMP", "image/bmp", true, Set.of("bmp")),
    JPEG("JPEG", "image/jpeg", false, Set.of("jpg", "jpeg"));

    private final String formatName;
    private final String mimeType;
    private final boolean lossless;
    private final Set<String> extensions;

    SupportedImageFormat(String formatName, String mimeType, boolean lossless, Set<String> extensions) {
        this.formatName = formatName;
        this.mimeType = mimeType;
        this.lossless = lossless;
        this.extensions = extensions;
    }

    /**
     * Maps an ImageIO {@code ImageReader.getFormatName()} value to a supported format.
     */
    public static SupportedImageFormat fromImageReaderFormat(String readerFormatName) {
        if (readerFormatName == null || readerFormatName.isBlank()) {
            throw new UnsupportedImageFormatException("Unable to determine image format");
        }
        String normalized = readerFormatName.trim().toLowerCase(Locale.ROOT);
        if ("png".equals(normalized)) {
            return PNG;
        }
        if ("bmp".equals(normalized)) {
            return BMP;
        }
        if ("jpeg".equals(normalized) || "jpg".equals(normalized)) {
            return JPEG;
        }
        throw new UnsupportedImageFormatException(
                "Unsupported image format '" + readerFormatName + "'. Supported formats are PNG, BMP, and JPEG/JPG"
        );
    }

    /**
     * Checks whether a given lowercase file extension belongs to a supported image format.
     */
    public static boolean isAllowedExtension(String extension) {
        if (extension == null || extension.isBlank()) {
            return false;
        }
        String normalized = extension.trim().toLowerCase(Locale.ROOT);
        return Arrays.stream(values()).anyMatch(fmt -> fmt.extensions.contains(normalized));
    }
}
