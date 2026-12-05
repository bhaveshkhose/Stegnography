package com.example.stegnography.response;

import com.example.stegnography.enums.SupportedImageFormat;
import lombok.Builder;
import lombok.Getter;

import java.awt.image.BufferedImage;


@Getter
@Builder
public class ValidatedImage {

    private final BufferedImage image;
    private final SupportedImageFormat format;
    private final String sanitizedFileName;
    private final String mimeType;
    private final long fileSizeBytes;

}
