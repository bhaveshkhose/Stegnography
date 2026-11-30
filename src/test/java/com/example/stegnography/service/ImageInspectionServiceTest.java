package com.example.stegnography.service;

import com.example.stegnography.dto.response.ImageInspectionResponse;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class ImageInspectionServiceTest {

    private final ImageValidationService validationService = new ImageValidationService();
    private final CapacityService capacityService = new CapacityService(validationService);
    private final ImageInspectionService inspectionService = new ImageInspectionService(validationService, capacityService);

    @Test
    void inspectImage_rgbaPng_returnsFullMetadataAndRgbStats() throws IOException {
        BufferedImage img = new BufferedImage(20, 10, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 10; y++) {
            for (int x = 0; x < 20; x++) {
                img.setRGB(x, y, new Color(100, 150, 200, 255).getRGB());
            }
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        assertTrue(ImageIO.write(img, "png", out));

        MockMultipartFile file = new MockMultipartFile("image", "alpha_sample.png", "image/png", out.toByteArray());
        ImageInspectionResponse response = inspectionService.inspectImage(file);

        assertEquals("alpha_sample.png", response.getFileName());
        assertEquals("PNG", response.getFormat());
        assertEquals("image/png", response.getMimeType());
        assertEquals(20, response.getWidth());
        assertEquals(10, response.getHeight());
        assertEquals(200L, response.getTotalPixels());
        assertEquals("RGBA", response.getImageType());
        assertTrue(response.isLossless());
        assertTrue(response.getEstimatedCapacityBytes() > 0);
        assertNotNull(response.getRgbInfo());
        assertTrue(response.getRgbInfo().isHasAlpha());
        assertEquals(100.0, response.getRgbInfo().getMeanRed());
        assertEquals(150.0, response.getRgbInfo().getMeanGreen());
        assertEquals(200.0, response.getRgbInfo().getMeanBlue());
    }

    @Test
    void inspectImage_jpeg_marksLossyFormat() throws IOException {
        BufferedImage img = new BufferedImage(30, 30, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        assertTrue(ImageIO.write(img, "jpg", out));

        MockMultipartFile file = new MockMultipartFile("image", "photo.jpg", "image/jpeg", out.toByteArray());
        ImageInspectionResponse response = inspectionService.inspectImage(file);

        assertEquals("JPEG", response.getFormat());
        assertFalse(response.isLossless());
        assertTrue(response.getSteganographyNote().contains("Lossy"));
    }
}
