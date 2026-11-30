package com.example.stegnography.utility;

/**
 * Shared constants for image validation, capacity calculation, and payload framing.
 */
public final class SteganographyConstants {

    private SteganographyConstants() {
    }

    public static final long MAX_IMAGE_FILE_SIZE_BYTES = 10L * 1024 * 1024;

    public static final int MIN_LSB_BITS = 1;
    public static final int MAX_LSB_BITS = 4;
    public static final int DEFAULT_LSB_BITS = 1;

    public static final int RGB_CHANNELS = 3;
    public static final int GRAYSCALE_CHANNELS = 1;

    /**
     * Reserved metadata header size in bytes:
     * Magic (4B) + Version (1B) + PayloadType (1B) + Flags (1B) + Algorithm (1B)
     * + LsbDepth (1B) + FilenameLength (2B) + PayloadLength (4B) + Reserved (1B) + SHA-256 Checksum (32B) = 48 bytes.
     */
    public static final int RESERVED_HEADER_BYTES = 48;
    public static final long RESERVED_HEADER_BITS = RESERVED_HEADER_BYTES * 8L;

    /**
     * Additional payload overhead when password-based AES-GCM encryption is enabled:
     * PBKDF2 Salt (16B) + GCM IV (12B) + GCM Auth Tag (16B) = 44 bytes.
     */
    public static final int AES_GCM_OVERHEAD_BYTES = 16 + 12 + 16;
}
