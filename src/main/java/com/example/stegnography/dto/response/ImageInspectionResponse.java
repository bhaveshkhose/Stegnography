package com.example.stegnography.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Detailed metadata and baseline steganographic capacity returned by image inspection.
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImageInspectionResponse {

    private String fileName;
    private String format;
    private String mimeType;
    private long fileSize;
    private int width;
    private int height;
    private String colorModel;
    private long totalPixels;
    private long estimatedCapacityBytes;
    private String imageType;
    private String bufferedImageType;
    private boolean lossless;
    private String steganographyNote;
    private RgbInfoResponse rgbInfo;
}
