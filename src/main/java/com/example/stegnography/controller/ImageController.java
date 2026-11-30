package com.example.stegnography.controller;

import com.example.stegnography.dto.response.ApiResponse;
import com.example.stegnography.dto.response.ImageInspectionResponse;
import com.example.stegnography.service.ImageInspectionService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * REST endpoints for image validation and metadata inspection.
 */
@RestController
@RequestMapping("/api/images")
public class ImageController {

    private final ImageInspectionService imageInspectionService;

    public ImageController(ImageInspectionService imageInspectionService) {
        this.imageInspectionService = imageInspectionService;
    }

    /**
     * Validates an uploaded PNG/BMP/JPEG image and returns metadata and baseline LSB capacity.
     */
    @PostMapping(value = "/inspect", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ImageInspectionResponse>> inspectImage(
            @RequestParam("image") MultipartFile image
    ) {
        ImageInspectionResponse response = imageInspectionService.inspectImage(image);
        return ResponseEntity.ok(ApiResponse.success("Image inspected successfully", response));
    }
}
