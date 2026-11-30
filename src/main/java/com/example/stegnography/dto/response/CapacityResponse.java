package com.example.stegnography.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Detailed payload capacity breakdown returned by capacity calculation.
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CapacityResponse {

    private String fileName;
    private String format;
    private String algorithm;
    private int width;
    private int height;
    private int channels;
    private int lsbBits;
    private long totalAvailableBits;
    private long reservedHeaderBits;
    private long availablePayloadBits;
    private long availablePayloadBytes;
    private long estimatedMaxTextLength;
    private long estimatedMaxEncryptedPayloadBytes;
    private boolean lossless;
    private String capacityFormula;
}
