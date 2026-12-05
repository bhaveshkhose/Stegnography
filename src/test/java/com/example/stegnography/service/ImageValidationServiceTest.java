package com.example.stegnography.service;

import com.example.stegnography.response.ValidatedImage;
import com.example.stegnography.enums.SupportedImageFormat;
import com.example.stegnography.exception.InvalidImageException;
import com.example.stegnography.exception.UnsupportedImageFormatException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class ImageValidationServiceTest {

    private final ImageValidationService validationService = new ImageValidationService();

    @Test
    void validateAndRead_validPng_succeeds() throws IOException {
        byte[] pngBytes = createImageBytes(40, 30, BufferedImage.TYPE_INT_RGB, "png");
        MockMultipartFile file = new MockMultipartFile("image", "sample.png", "image/png", pngBytes);

        ValidatedImage result = validationService.validateAndRead(file);

        assertEquals(SupportedImageFormat.PNG, result.getFormat());
        assertEquals("image/png", result.getMimeType());
        assertEquals("sample.png", result.getSanitizedFileName());
        assertEquals(40, result.getImage().getWidth());
        assertEquals(30, result.getImage().getHeight());
    }

    @Test
    void validateAndRead_validBmpAndJpeg_succeeds() throws IOException {
        byte[] bmpBytes = createImageBytes(20, 20, BufferedImage.TYPE_INT_RGB, "bmp");
        MockMultipartFile bmpFile = new MockMultipartFile("image", "sample.bmp", "image/bmp", bmpBytes);
        assertEquals(SupportedImageFormat.BMP, validationService.validateAndRead(bmpFile).getFormat());

        byte[] jpgBytes = createImageBytes(20, 20, BufferedImage.TYPE_INT_RGB, "jpg");
        MockMultipartFile jpgFile = new MockMultipartFile("image", "photo.jpeg", "image/jpeg", jpgBytes);
        assertEquals(SupportedImageFormat.JPEG, validationService.validateAndRead(jpgFile).getFormat());
    }

    @Test
    void validateAndRead_emptyOrNullFile_throwsInvalidImage() {
        assertThrows(InvalidImageException.class, () -> validationService.validateAndRead(null));

        MockMultipartFile empty = new MockMultipartFile("image", "empty.png", "image/png", new byte[0]);
        assertThrows(InvalidImageException.class, () -> validationService.validateAndRead(empty));
    }

    @Test
    void validateAndRead_nonImageDisguisedAsPng_throwsInvalidImage() {
        MockMultipartFile fakePng = new MockMultipartFile(
                "image",
                "fake.png",
                "image/png",
                "not a real png payload".getBytes(StandardCharsets.UTF_8)
        );
        assertThrows(InvalidImageException.class, () -> validationService.validateAndRead(fakePng));
    }

    @Test
    void validateAndRead_unsupportedGifFormat_throwsUnsupportedFormat() throws IOException {
        byte[] gifBytes = createImageBytes(16, 16, BufferedImage.TYPE_INT_RGB, "gif");
        MockMultipartFile gifWithPngExt = new MockMultipartFile("image", "spoofed.png", "image/png", gifBytes);
        assertThrows(UnsupportedImageFormatException.class, () -> validationService.validateAndRead(gifWithPngExt));

        MockMultipartFile gifFile = new MockMultipartFile("image", "anim.gif", "image/gif", gifBytes);
        assertThrows(UnsupportedImageFormatException.class, () -> validationService.validateAndRead(gifFile));
    }

    @Test
    void validateAndRead_corruptedPng_throwsInvalidImage() throws IOException {
        byte[] validPng = createImageBytes(32, 32, BufferedImage.TYPE_INT_RGB, "png");
        byte[] truncated = new byte[Math.min(24, validPng.length)];
        System.arraycopy(validPng, 0, truncated, 0, truncated.length);

        MockMultipartFile corrupted = new MockMultipartFile("image", "corrupt.png", "image/png", truncated);
        assertThrows(InvalidImageException.class, () -> validationService.validateAndRead(corrupted));
    }

    @Test
    void validateAndRead_pathTraversalFilename_throwsInvalidImage() throws IOException {
        byte[] pngBytes = createImageBytes(16, 16, BufferedImage.TYPE_INT_RGB, "png");
        MockMultipartFile traversal = new MockMultipartFile("image", "../../etc/passwd.png", "image/png", pngBytes);
        assertThrows(InvalidImageException.class, () -> validationService.validateAndRead(traversal));
    }

    @Test
    void validateAndRead_oversizedFile_throwsInvalidImage() {
        byte[] oversized = new byte[10 * 1024 * 1024 + 1];
        MockMultipartFile largeFile = new MockMultipartFile("image", "huge.png", "image/png", oversized);
        assertThrows(InvalidImageException.class, () -> validationService.validateAndRead(largeFile));
    }

    private byte[] createImageBytes(int width, int height, int type, String format) throws IOException {
        BufferedImage img = new BufferedImage(width, height, type);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                img.setRGB(x, y, new Color((x * 7) % 255, (y * 11) % 255, 120).getRGB());
            }
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        assertTrue(ImageIO.write(img, format, out));
        return out.toByteArray();
    }
}
