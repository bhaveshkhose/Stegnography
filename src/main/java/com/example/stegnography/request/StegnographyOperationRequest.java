package com.example.stegnography.request;


import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StegnographyOperationRequest {

    private String operationType;

    private String imageName;

    private Integer imageWidth;

    private Integer imageHeight;

    private double imageSizeBytes;

    private int byteStorageLimit;

    private Integer messageLength;

    private Long processingTimeMs;

    private String status;
}