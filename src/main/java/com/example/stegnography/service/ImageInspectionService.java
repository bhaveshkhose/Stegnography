package com.example.stegnography.service;

import com.example.stegnography.dto.ValidatedImage;
import com.example.stegnography.dto.response.CapacityResponse;
import com.example.stegnography.dto.response.ImageInspectionResponse;
import com.example.stegnography.dto.response.RgbInfoResponse;
import com.example.stegnography.enums.SteganographyAlgorithm;
import com.example.stegnography.enums.SupportedImageFormat;
import com.example.stegnography.utility.SteganographyConstants;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.awt.color.ColorSpace;
import java.awt.image.BufferedImage;
import java.awt.image.ColorModel;
import java.awt.image.IndexColorModel;
import java.util.ArrayList;
import java.util.List;

/**
 * Inspects validated images to extract dimensions, color model metadata,
 * RGB channel statistics, and baseline 1-LSB steganographic capacity.
 */
@Service
public class ImageInspectionService {

    private final ImageValidationService imageValidationService;
    private final CapacityService capacityService;

    public ImageInspectionService(
            ImageValidationService imageValidationService,
            CapacityService capacityService
    ) {
        this.imageValidationService = imageValidationService;
        this.capacityService = capacityService;
    }

    /**
     * Validates and inspects an uploaded image file.
     */
    public ImageInspectionResponse inspectImage(MultipartFile file) {
        ValidatedImage validated = imageValidationService.validateAndRead(file);
        BufferedImage image = validated.getImage();
        SupportedImageFormat format = validated.getFormat();

        int width = image.getWidth();
        int height = image.getHeight();
        long totalPixels = (long) width * height;

        CapacityResponse defaultCapacity = capacityService.calculateCapacity(
                validated,
                SteganographyConstants.DEFAULT_LSB_BITS,
                SteganographyAlgorithm.LSB
        );

        RgbInfoResponse rgbInfo = extractRgbInfo(image, totalPixels);

        return ImageInspectionResponse.builder()
                .fileName(validated.getSanitizedFileName())
                .format(format.getFormatName())
                .mimeType(validated.getMimeType())
                .fileSize(validated.getFileSizeBytes())
                .width(width)
                .height(height)
                .colorModel(image.getColorModel().getClass().getSimpleName())
                .totalPixels(totalPixels)
                .estimatedCapacityBytes(defaultCapacity.getAvailablePayloadBytes())
                .imageType(resolveLogicalImageType(image.getColorModel()))
                .bufferedImageType(resolveBufferedImageTypeName(image.getType()))
                .lossless(format.isLossless())
                .steganographyNote(buildSteganographyNote(format))
                .rgbInfo(rgbInfo)
                .build();
    }

    private RgbInfoResponse extractRgbInfo(BufferedImage image, long totalPixels) {
        ColorModel colorModel = image.getColorModel();
        int[] componentSizes = colorModel.getComponentSize();
        List<Integer> bitDepths = new ArrayList<>();
        if (componentSizes != null) {
            for (int size : componentSizes) {
                bitDepths.add(size);
            }
        }

        long sumR = 0L;
        long sumG = 0L;
        long sumB = 0L;
        int width = image.getWidth();
        int height = image.getHeight();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int rgb = image.getRGB(x, y);
                sumR += (rgb >> 16) & 0xFF;
                sumG += (rgb >> 8) & 0xFF;
                sumB += rgb & 0xFF;
            }
        }

        return RgbInfoResponse.builder()
                .colorChannels(colorModel.getNumColorComponents())
                .totalComponents(colorModel.getNumComponents())
                .hasAlpha(colorModel.hasAlpha())
                .bitsPerPixel(colorModel.getPixelSize())
                .channelBitDepths(bitDepths)
                .colorSpace(resolveColorSpaceName(colorModel.getColorSpace().getType()))
                .meanRed(roundTwoDecimals((double) sumR / totalPixels))
                .meanGreen(roundTwoDecimals((double) sumG / totalPixels))
                .meanBlue(roundTwoDecimals((double) sumB / totalPixels))
                .build();
    }

    private String resolveLogicalImageType(ColorModel colorModel) {
        if (colorModel instanceof IndexColorModel) {
            return colorModel.hasAlpha() ? "INDEXED_ALPHA" : "INDEXED";
        }
        if (colorModel.getColorSpace().getType() == ColorSpace.TYPE_GRAY) {
            return colorModel.hasAlpha() ? "GRAYSCALE_ALPHA" : "GRAYSCALE";
        }
        return colorModel.hasAlpha() ? "RGBA" : "RGB";
    }

    private String resolveColorSpaceName(int colorSpaceType) {
        return switch (colorSpaceType) {
            case ColorSpace.TYPE_RGB -> "RGB";
            case ColorSpace.TYPE_GRAY -> "GRAY";
            case ColorSpace.TYPE_CMYK -> "CMYK";
            case ColorSpace.TYPE_YCbCr -> "YCbCr";
            default -> "OTHER(" + colorSpaceType + ")";
        };
    }

    private String resolveBufferedImageTypeName(int type) {
        return switch (type) {
            case BufferedImage.TYPE_INT_RGB -> "TYPE_INT_RGB";
            case BufferedImage.TYPE_INT_ARGB -> "TYPE_INT_ARGB";
            case BufferedImage.TYPE_INT_ARGB_PRE -> "TYPE_INT_ARGB_PRE";
            case BufferedImage.TYPE_INT_BGR -> "TYPE_INT_BGR";
            case BufferedImage.TYPE_3BYTE_BGR -> "TYPE_3BYTE_BGR";
            case BufferedImage.TYPE_4BYTE_ABGR -> "TYPE_4BYTE_ABGR";
            case BufferedImage.TYPE_4BYTE_ABGR_PRE -> "TYPE_4BYTE_ABGR_PRE";
            case BufferedImage.TYPE_BYTE_GRAY -> "TYPE_BYTE_GRAY";
            case BufferedImage.TYPE_USHORT_GRAY -> "TYPE_USHORT_GRAY";
            case BufferedImage.TYPE_BYTE_BINARY -> "TYPE_BYTE_BINARY";
            case BufferedImage.TYPE_BYTE_INDEXED -> "TYPE_BYTE_INDEXED";
            default -> "TYPE_CUSTOM(" + type + ")";
        };
    }

    private String buildSteganographyNote(SupportedImageFormat format) {
        if (format.isLossless()) {
            return "Lossless format suitable for spatial-domain LSB steganography (1-LSB baseline shown).";
        }
        return "Lossy JPEG format: inspection and capacity estimation are available, "
                + "but saving stego output requires a lossless format such as PNG or BMP to preserve LSB bits.";
    }

    private double roundTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
