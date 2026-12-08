package com.example.stegnography.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Metadata returned in response headers for a secure encoded image. */
@Getter
@AllArgsConstructor
public class SecureEncodeResult {

    private final byte[] imageBytes;
    private final String downloadFileName;
    private final int lsbDepth;
    private final int messageBytes;
    private final int embeddedPayloadBytes;
}
