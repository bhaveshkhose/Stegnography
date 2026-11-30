package com.example.stegnography.controller;

import com.example.stegnography.exception.GlobalExceptionHandler;
import com.example.stegnography.service.CapacityService;
import com.example.stegnography.service.ImageInspectionService;
import com.example.stegnography.service.ImageValidationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class Phase2ControllersTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ImageValidationService validationService = new ImageValidationService();
        CapacityService capacityService = new CapacityService(validationService);
        ImageInspectionService inspectionService = new ImageInspectionService(validationService, capacityService);

        mockMvc = MockMvcBuilders
                .standaloneSetup(new ImageController(inspectionService), new SteganographyController(capacityService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void inspectEndpoint_validPng_returnsStructuredSuccess() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "image",
                "sample.png",
                "image/png",
                createPngBytes(50, 40)
        );

        mockMvc.perform(multipart("/api/images/inspect").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.fileName").value("sample.png"))
                .andExpect(jsonPath("$.data.format").value("PNG"))
                .andExpect(jsonPath("$.data.width").value(50))
                .andExpect(jsonPath("$.data.height").value(40))
                .andExpect(jsonPath("$.data.totalPixels").value(2000));
    }

    @Test
    void inspectEndpoint_invalidImage_returnsConsistentError() throws Exception {
        MockMultipartFile invalid = new MockMultipartFile(
                "image",
                "bad.png",
                "image/png",
                "not-an-image".getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/images/inspect").file(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode").value("INVALID_IMAGE"));
    }

    @Test
    void capacityEndpoint_validPngWithLsb2_returnsCapacity() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "image",
                "carrier.png",
                "image/png",
                createPngBytes(100, 100)
        );

        mockMvc.perform(multipart("/api/steganography/capacity")
                        .file(file)
                        .param("lsbDepth", "2")
                        .param("algorithm", "LSB"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.channels").value(3))
                .andExpect(jsonPath("$.data.lsbBits").value(2))
                .andExpect(jsonPath("$.data.totalAvailableBits").value(60000));
    }

    @Test
    void capacityEndpoint_invalidLsbDepth_returnsConsistentError() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "image",
                "carrier.png",
                "image/png",
                createPngBytes(40, 40)
        );

        mockMvc.perform(multipart("/api/steganography/capacity")
                        .file(file)
                        .param("lsbDepth", "5"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode").value("INVALID_PARAMETER"));
    }

    private byte[] createPngBytes(int width, int height) throws IOException {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }
}
