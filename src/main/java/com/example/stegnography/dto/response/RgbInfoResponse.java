package com.example.stegnography.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Channel and RGB summary statistics extracted from an inspected image.
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RgbInfoResponse {

    private int colorChannels;
    private int totalComponents;
    private boolean hasAlpha;
    private int bitsPerPixel;
    private List<Integer> channelBitDepths;
    private String colorSpace;
    private double meanRed;
    private double meanGreen;
    private double meanBlue;
}
