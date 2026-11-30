package com.example.stegnography.dto;

import com.example.stegnography.enums.SupportedImageFormat;
import lombok.Builder;
import lombok.Getter;

import java.awt.image.BufferedImage;

/**
 * Holds a validated and decoded image together with its verified container metadata.
 */
@Getter
@Builder
public class ValidatedImage {

    private final BufferedImage image;
    private final SupportedImageFormat format;
    private final String sanitizedFileName;
    private final String mimeType;
    private final long fileSizeBytes;
}
