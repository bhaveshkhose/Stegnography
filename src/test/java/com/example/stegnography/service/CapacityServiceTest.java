package com.example.stegnography.service;

import com.example.stegnography.dto.response.CapacityResponse;
import com.example.stegnography.enums.SteganographyAlgorithm;
import com.example.stegnography.exception.InvalidSteganographyParameterException;
import com.example.stegnography.utility.SteganographyConstants;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.*;

class CapacityServiceTest {

    private final CapacityService capacityService = new CapacityService(new ImageValidationService());

    @Test
    void calculateCapacity_rgbDifferentDimensionsAndLsbDepths_matchesFormula() {
        BufferedImage img = new BufferedImage(100, 50, BufferedImage.TYPE_INT_RGB);

        CapacityResponse lsb1 = capacityService.calculateCapacity(img, 1, SteganographyAlgorithm.LSB);
        assertEquals(100, lsb1.getWidth());
        assertEquals(50, lsb1.getHeight());
        assertEquals(3, lsb1.getChannels());
        assertEquals(1, lsb1.getLsbBits());
        assertEquals(15000L, lsb1.getTotalAvailableBits());
        assertEquals(SteganographyConstants.RESERVED_HEADER_BITS, lsb1.getReservedHeaderBits());
        assertEquals((15000L - SteganographyConstants.RESERVED_HEADER_BITS) / 8L, lsb1.getAvailablePayloadBytes());

        CapacityResponse lsb2 = capacityService.calculateCapacity(img, 2, SteganographyAlgorithm.LSB);
        assertEquals(30000L, lsb2.getTotalAvailableBits());
        assertEquals((30000L - SteganographyConstants.RESERVED_HEADER_BITS) / 8L, lsb2.getAvailablePayloadBytes());

        CapacityResponse lsb4 = capacityService.calculateCapacity(img, 4, SteganographyAlgorithm.LSB);
        assertEquals(60000L, lsb4.getTotalAvailableBits());
        assertEquals((60000L - SteganographyConstants.RESERVED_HEADER_BITS) / 8L, lsb4.getAvailablePayloadBytes());
    }

    @Test
    void calculateCapacity_grayscaleImage_usesSingleChannel() {
        BufferedImage gray = new BufferedImage(100, 100, BufferedImage.TYPE_BYTE_GRAY);

        CapacityResponse response = capacityService.calculateCapacity(gray, 1, SteganographyAlgorithm.LSB);

        assertEquals(1, response.getChannels());
        assertEquals(10000L, response.getTotalAvailableBits());
        assertEquals((10000L - SteganographyConstants.RESERVED_HEADER_BITS) / 8L, response.getAvailablePayloadBytes());
    }

    @Test
    void calculateCapacity_tinyImageSmallerThanHeader_returnsZeroPayloadBytes() {
        BufferedImage tiny = new BufferedImage(5, 5, BufferedImage.TYPE_INT_RGB);

        CapacityResponse response = capacityService.calculateCapacity(tiny, 1, SteganographyAlgorithm.LSB);

        assertEquals(75L, response.getTotalAvailableBits());
        assertEquals(0L, response.getAvailablePayloadBits());
        assertEquals(0L, response.getAvailablePayloadBytes());
        assertEquals(0L, response.getEstimatedMaxEncryptedPayloadBytes());
    }

    @Test
    void calculateCapacity_invalidLsbDepthOrAlgorithm_throwsException() {
        BufferedImage img = new BufferedImage(50, 50, BufferedImage.TYPE_INT_RGB);

        assertThrows(InvalidSteganographyParameterException.class,
                () -> capacityService.calculateCapacity(img, 0, SteganographyAlgorithm.LSB));
        assertThrows(InvalidSteganographyParameterException.class,
                () -> capacityService.calculateCapacity(img, 5, SteganographyAlgorithm.LSB));
        assertThrows(InvalidSteganographyParameterException.class,
                () -> SteganographyAlgorithm.fromString("DCT"));
    }
}
