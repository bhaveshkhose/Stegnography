package com.example.stegnography.service;


import com.example.stegnography.entity.StegnographyOperation;
import com.example.stegnography.repository.StegnographyOperationRepository;
import com.example.stegnography.request.StegnographyOperationRequest;
import com.example.stegnography.response.StegnographyOperationResponse;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.awt.image.BufferedImage;

@Service
public class StegnographyOperationService {

    private final StegnographyOperationRepository stegnographyOperationRepository;
    private final StegnoService stegnoService ;
    private final ImageValidationService imageValidationService;


    public StegnographyOperationService(StegnographyOperationRepository stegnographyOperationRepository, StegnoService stegnoService, ImageValidationService imageValidationService) {
        this.stegnographyOperationRepository = stegnographyOperationRepository;
        this.stegnoService = stegnoService;
        this.imageValidationService = imageValidationService;
    }

    public StegnographyOperationResponse saveOperation(
            StegnographyOperationRequest dto , MultipartFile image ){

        BufferedImage bufferedImage = imageValidationService.validateImage(image);
        int byteStorageLimit = imageValidationService.characterLimit(bufferedImage);

        StegnographyOperation stegnographyOperation =
                StegnographyOperation.builder()
                        .operationType(dto.getOperationType())
                        .imageName(image.getOriginalFilename())
                        .imageWidth(bufferedImage.getWidth())
                        .imageHeight(bufferedImage.getHeight())
                        .imageSizeBytes(imageValidationService.imageSizeBytes(bufferedImage))
                        .byteStorageLimit(byteStorageLimit)
                        .messageLength(dto.getMessageLength())
                        .processingTimeMs(dto.getProcessingTimeMs())
                        .status(dto.getStatus())
                        .build();

        StegnographyOperation operation = stegnographyOperationRepository.save(stegnographyOperation);


        return  convertToResponseDTO(operation);


    }

    private StegnographyOperationResponse convertToResponseDTO(
            StegnographyOperation operation) {

        return StegnographyOperationResponse.builder()
                .id(operation.getId())
                .operationType(operation.getOperationType())
                .imageName(operation.getImageName())
                .imageWidth(operation.getImageWidth())
                .imageHeight(operation.getImageHeight())
                .imageSizeBytes(operation.getImageSizeBytes())
                .messageLength(operation.getMessageLength())
                .processingTimeMs(operation.getProcessingTimeMs())
                .status(operation.getStatus())
                .createdAt(operation.getCreatedAt())
                .build();
    }
}
