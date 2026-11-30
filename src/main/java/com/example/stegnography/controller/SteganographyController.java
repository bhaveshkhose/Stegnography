package com.example.stegnography.controller;

import com.example.stegnography.dto.response.ApiResponse;
import com.example.stegnography.dto.response.CapacityResponse;
import com.example.stegnography.service.CapacityService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * REST endpoints for steganography capacity calculation and embedding/extraction workflows.
 */
@RestController
@RequestMapping("/api/steganography")
public class SteganographyController {

    private final CapacityService capacityService;

    public SteganographyController(CapacityService capacityService) {
        this.capacityService = capacityService;
    }

    /**
     * Calculates payload capacity for an uploaded image given an LSB bit depth and algorithm.
     */
    @PostMapping(value = "/capacity", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<CapacityResponse>> calculateCapacity(
            @RequestParam("image") MultipartFile image,
            @RequestParam(value = "lsbDepth", defaultValue = "1") int lsbDepth,
            @RequestParam(value = "algorithm", defaultValue = "LSB") String algorithm
    ) {
        CapacityResponse response = capacityService.calculateCapacity(image, lsbDepth, algorithm);
        return ResponseEntity.ok(ApiResponse.success("Capacity calculated successfully", response));
    }
}
