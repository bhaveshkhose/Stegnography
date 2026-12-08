package com.example.stegnography.service;

import com.example.stegnography.exception.InvalidPayloadException;
import com.example.stegnography.response.SecureEncodeResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SecureSteganographyServiceTest {

    private SecureSteganographyService service;

    @BeforeEach
    void setUp() {
        ImageValidationService validationService = new ImageValidationService();
        CapacityService capacityService = new CapacityService(validationService);
        service = new SecureSteganographyService(validationService, capacityService);
    }

    @Test
    void encodeThenDecodeAutomaticallyFindsDepth() throws Exception {
        MockMultipartFile source = new MockMultipartFile(
                "image", "carrier.png", "image/png", createPngBytes(100, 100)
        );

        SecureEncodeResult encoded = service.encode(source, "Meet me at 6 PM", "correct-horse", 2);
        MockMultipartFile encodedImage = new MockMultipartFile(
                "image", encoded.getDownloadFileName(), "image/png", encoded.getImageBytes()
        );

        assertEquals("Meet me at 6 PM", service.decode(encodedImage, "correct-horse", 0));
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        MockMultipartFile source = new MockMultipartFile(
                "image", "carrier.png", "image/png", createPngBytes(100, 100)
        );
        SecureEncodeResult encoded = service.encode(source, "secret message", "correct-horse", 1);
        MockMultipartFile encodedImage = new MockMultipartFile(
                "image", "encoded.png", "image/png", encoded.getImageBytes()
        );

        assertThrows(InvalidPayloadException.class,
                () -> service.decode(encodedImage, "wrong-pass", 0));
    }

    private byte[] createPngBytes(int width, int height) throws Exception {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                image.setRGB(x, y, ((x * 31) << 16) | ((y * 17) << 8) | (x + y));
            }
        }
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }
}
