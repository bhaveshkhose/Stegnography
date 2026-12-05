package com.example.stegnography.service;

import com.example.stegnography.response.ValidatedImage;
import com.example.stegnography.response.CapacityResponse;
import com.example.stegnography.enums.SteganographyAlgorithm;
import com.example.stegnography.exception.InvalidSteganographyParameterException;
import com.example.stegnography.utility.SteganographyConstants;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.awt.color.ColorSpace;
import java.awt.image.BufferedImage;
import java.awt.image.ColorModel;

/**
 * Reusable service for calculating steganographic embedding capacity while
 * accounting for image dimensions, usable color channels, LSB bit depth,
 * and reserved payload header metadata.
 */
@Service
public class CapacityService {

    private final ImageValidationService imageValidationService;

    public CapacityService(ImageValidationService imageValidationService) {
        this.imageValidationService = imageValidationService;
    }

    /**
     * Validates an uploaded image and computes capacity for the given LSB depth and algorithm.
     */
    public CapacityResponse calculateCapacity(MultipartFile file, int lsbBits, String algorithmName) {
        SteganographyAlgorithm algorithm = SteganographyAlgorithm.fromString(algorithmName);
        validateLsbDepth(lsbBits);
        ValidatedImage validatedImage = imageValidationService.validateAndRead(file);
        return calculateCapacity(validatedImage, lsbBits, algorithm);
    }

    /**
     * Computes capacity from a previously validated image.
     */
    public CapacityResponse calculateCapacity(
            ValidatedImage validatedImage,
            int lsbBits,
            SteganographyAlgorithm algorithm
    ) {
        CapacityResponse base = calculateCapacity(validatedImage.getImage(), lsbBits, algorithm);
        return CapacityResponse.builder()
                .fileName(validatedImage.getSanitizedFileName())
                .format(validatedImage.getFormat().getFormatName())
                .algorithm(base.getAlgorithm())
                .width(base.getWidth())
                .height(base.getHeight())
                .channels(base.getChannels())
                .lsbBits(base.getLsbBits())
                .totalAvailableBits(base.getTotalAvailableBits())
                .reservedHeaderBits(base.getReservedHeaderBits())
                .availablePayloadBits(base.getAvailablePayloadBits())
                .availablePayloadBytes(base.getAvailablePayloadBytes())
                .estimatedMaxTextLength(base.getEstimatedMaxTextLength())
                .estimatedMaxEncryptedPayloadBytes(base.getEstimatedMaxEncryptedPayloadBytes())
                .lossless(validatedImage.getFormat().isLossless())
                .capacityFormula(base.getCapacityFormula())
                .build();
    }

    /**
     * Core capacity formula reused across inspection, capacity API, and encoding.
     */
    public CapacityResponse calculateCapacity(
            BufferedImage image,
            int lsbBits,
            SteganographyAlgorithm algorithm
    ) {
        if (image == null) {
            throw new InvalidSteganographyParameterException("Image must not be null");
        }
        if (algorithm == null) {
            throw new InvalidSteganographyParameterException("Steganography algorithm must not be null");
        }
        validateLsbDepth(lsbBits);

        int width = image.getWidth();
        int height = image.getHeight();
        int channels = determineEmbeddableChannels(image);

        long totalAvailableBits = (long) width * height * channels * lsbBits;
        long reservedHeaderBits = SteganographyConstants.RESERVED_HEADER_BITS;
        long availablePayloadBits = Math.max(0L, totalAvailableBits - reservedHeaderBits);
        long availablePayloadBytes = availablePayloadBits / 8L;
        long maxEncryptedBytes = Math.max(0L, availablePayloadBytes - SteganographyConstants.AES_GCM_OVERHEAD_BYTES);

        return CapacityResponse.builder()
                .algorithm(algorithm.getCode())
                .width(width)
                .height(height)
                .channels(channels)
                .lsbBits(lsbBits)
                .totalAvailableBits(totalAvailableBits)
                .reservedHeaderBits(reservedHeaderBits)
                .availablePayloadBits(availablePayloadBits)
                .availablePayloadBytes(availablePayloadBytes)
                .estimatedMaxTextLength(availablePayloadBytes)
                .estimatedMaxEncryptedPayloadBytes(maxEncryptedBytes)
                .capacityFormula("(width * height * channels * lsbBits - " + reservedHeaderBits + ") / 8")
                .build();
    }

    /**
     * Validates that the requested LSB bit depth is within [1, 4].
     */
    public void validateLsbDepth(int lsbBits) {
        if (lsbBits < SteganographyConstants.MIN_LSB_BITS || lsbBits > SteganographyConstants.MAX_LSB_BITS) {
            throw new InvalidSteganographyParameterException(
                    "LSB depth must be between "
                            + SteganographyConstants.MIN_LSB_BITS
                            + " and "
                            + SteganographyConstants.MAX_LSB_BITS
                            + ", got: "
                            + lsbBits
            );
        }
    }

    /**
     * Determines the number of independent color channels suitable for LSB embedding.
     * Grayscale images expose 1 luminance channel; RGB/RGBA/Indexed images embed across 3 RGB channels
     * (alpha is intentionally excluded to avoid visible transparency artifacts).
     */
    public int determineEmbeddableChannels(BufferedImage image) {
        ColorModel colorModel = image.getColorModel();
        if (colorModel != null && colorModel.getColorSpace().getType() == ColorSpace.TYPE_GRAY) {
            return SteganographyConstants.GRAYSCALE_CHANNELS;
        }
        return SteganographyConstants.RGB_CHANNELS;
    }
}
