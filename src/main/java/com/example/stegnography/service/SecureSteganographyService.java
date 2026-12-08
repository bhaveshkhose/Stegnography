package com.example.stegnography.service;

import com.example.stegnography.exception.InvalidPayloadException;
import com.example.stegnography.exception.InvalidSteganographyParameterException;
import com.example.stegnography.response.SecureEncodeResult;
import com.example.stegnography.response.ValidatedImage;
import com.example.stegnography.utility.FileNameSanitizer;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import javax.imageio.ImageIO;
import java.awt.color.ColorSpace;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;

/** Password-protected, tamper-detectable RGB LSB steganography. */
@Service
public class SecureSteganographyService {

    private static final byte[] MAGIC = {'S', 'G', 'P', '1'};
    private static final int VERSION = 1;
    private static final int PREFIX_BYTES = 10;
    private static final int SALT_BYTES = 16;
    private static final int IV_BYTES = 12;
    private static final int HEADER_BYTES = PREFIX_BYTES + SALT_BYTES + IV_BYTES;
    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int PBKDF2_ITERATIONS = 120_000;
    private static final int GCM_TAG_BITS = 128;

    private final ImageValidationService imageValidationService;
    private final CapacityService capacityService;
    private final SecureRandom secureRandom = new SecureRandom();

    public SecureSteganographyService(
            ImageValidationService imageValidationService,
            CapacityService capacityService
    ) {
        this.imageValidationService = imageValidationService;
        this.capacityService = capacityService;
    }

    public SecureEncodeResult encode(
            MultipartFile imageFile,
            String message,
            String password,
            int lsbDepth
    ) {
        if (message == null || message.isEmpty()) {
            throw new InvalidSteganographyParameterException("Message must not be empty");
        }
        validatePassword(password);
        capacityService.validateLsbDepth(lsbDepth);

        ValidatedImage validated = imageValidationService.validateAndRead(imageFile);
        validateEmbeddableImage(validated);

        byte[] salt = randomBytes(SALT_BYTES);
        byte[] iv = randomBytes(IV_BYTES);
        byte[] plaintext = message.getBytes(StandardCharsets.UTF_8);
        byte[] ciphertext = encrypt(plaintext, password, salt, iv);
        byte[] frame = createFrame(ciphertext, salt, iv, lsbDepth);

        BufferedImage encoded = copyToArgb(validated.getImage());
        ensureFits(encoded, frame.length, lsbDepth);
        embedBytes(encoded, frame, lsbDepth);

        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            if (!ImageIO.write(encoded, "png", output)) {
                throw new InvalidPayloadException("Unable to create encoded PNG image");
            }
            return new SecureEncodeResult(
                    output.toByteArray(),
                    encodedFileName(validated.getSanitizedFileName()),
                    lsbDepth,
                    plaintext.length,
                    frame.length
            );
        } catch (IOException ex) {
            throw new InvalidPayloadException("Unable to create encoded PNG image", ex);
        }
    }

    public String decode(MultipartFile imageFile, String password, int requestedLsbDepth) {
        validatePassword(password);
        if (requestedLsbDepth < 0 || requestedLsbDepth > 4) {
            throw new InvalidSteganographyParameterException(
                    "LSB depth must be 0 (auto-detect) or between 1 and 4"
            );
        }

        ValidatedImage validated = imageValidationService.validateAndRead(imageFile);
        validateEmbeddableImage(validated);
        BufferedImage image = validated.getImage();
        int lsbDepth = requestedLsbDepth == 0 ? discoverDepth(image) : requestedLsbDepth;
        capacityService.validateLsbDepth(lsbDepth);

        byte[] prefix = extractBytes(image, PREFIX_BYTES, lsbDepth);
        FrameMetadata metadata = readMetadata(prefix, lsbDepth);
        ensureFits(image, HEADER_BYTES + metadata.ciphertextLength(), lsbDepth);

        byte[] frame = extractBytes(image, HEADER_BYTES + metadata.ciphertextLength(), lsbDepth);
        byte[] salt = Arrays.copyOfRange(frame, PREFIX_BYTES, PREFIX_BYTES + SALT_BYTES);
        byte[] iv = Arrays.copyOfRange(frame, PREFIX_BYTES + SALT_BYTES, HEADER_BYTES);
        byte[] ciphertext = Arrays.copyOfRange(frame, HEADER_BYTES, frame.length);

        try {
            return new String(decrypt(ciphertext, password, salt, iv), StandardCharsets.UTF_8);
        } catch (AEADBadTagException ex) {
            throw new InvalidPayloadException("Wrong password or damaged steganography payload");
        } catch (GeneralSecurityException ex) {
            throw new InvalidPayloadException("Unable to decrypt steganography payload");
        }
    }

    private void validatePassword(String password) {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new InvalidSteganographyParameterException(
                    "Password must contain at least " + MIN_PASSWORD_LENGTH + " characters"
            );
        }
    }

    private void validateEmbeddableImage(ValidatedImage validated) {
        BufferedImage image = validated.getImage();
        if (image.getColorModel().getColorSpace().getType() == ColorSpace.TYPE_GRAY) {
            throw new InvalidSteganographyParameterException(
                    "Secure encoding currently requires an RGB or RGBA image"
            );
        }
        if (!validated.getFormat().isLossless()) {
            throw new InvalidSteganographyParameterException(
                    "Use a PNG or BMP image. JPEG compression can destroy hidden bits"
            );
        }
    }

    private byte[] encrypt(byte[] plaintext, String password, byte[] salt, byte[] iv) {
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, deriveKey(password, salt), new GCMParameterSpec(GCM_TAG_BITS, iv));
            return cipher.doFinal(plaintext);
        } catch (GeneralSecurityException ex) {
            throw new InvalidPayloadException("Unable to encrypt message", ex);
        }
    }

    private byte[] decrypt(byte[] ciphertext, String password, byte[] salt, byte[] iv)
            throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, deriveKey(password, salt), new GCMParameterSpec(GCM_TAG_BITS, iv));
        return cipher.doFinal(ciphertext);
    }

    private SecretKey deriveKey(String password, byte[] salt) throws GeneralSecurityException {
        PBEKeySpec specification = new PBEKeySpec(
                password.toCharArray(), salt, PBKDF2_ITERATIONS, 256
        );
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return new SecretKeySpec(factory.generateSecret(specification).getEncoded(), "AES");
        } finally {
            specification.clearPassword();
        }
    }

    private byte[] createFrame(byte[] ciphertext, byte[] salt, byte[] iv, int lsbDepth) {
        ByteBuffer frame = ByteBuffer.allocate(HEADER_BYTES + ciphertext.length);
        frame.put(MAGIC).put((byte) VERSION).put((byte) lsbDepth).putInt(ciphertext.length);
        frame.put(salt).put(iv).put(ciphertext);
        return frame.array();
    }

    private FrameMetadata readMetadata(byte[] prefix, int expectedDepth) {
        ByteBuffer buffer = ByteBuffer.wrap(prefix);
        byte[] magic = new byte[MAGIC.length];
        buffer.get(magic);
        int version = Byte.toUnsignedInt(buffer.get());
        int storedDepth = Byte.toUnsignedInt(buffer.get());
        int ciphertextLength = buffer.getInt();
        if (!Arrays.equals(MAGIC, magic) || version != VERSION || storedDepth != expectedDepth) {
            throw new InvalidPayloadException("No secure payload found for the selected LSB depth");
        }
        if (ciphertextLength < 16) {
            throw new InvalidPayloadException("Secure payload is incomplete");
        }
        return new FrameMetadata(ciphertextLength);
    }

    private int discoverDepth(BufferedImage image) {
        for (int candidate = 1; candidate <= 4; candidate++) {
            if (capacityBytes(image, candidate) < PREFIX_BYTES) {
                continue;
            }
            try {
                FrameMetadata metadata = readMetadata(
                        extractBytes(image, PREFIX_BYTES, candidate), candidate
                );
                if (HEADER_BYTES + metadata.ciphertextLength() <= capacityBytes(image, candidate)) {
                    return candidate;
                }
            } catch (InvalidPayloadException ignored) {
                // The next LSB depth may contain the frame.
            }
        }
        throw new InvalidPayloadException("No secure steganography payload was found");
    }

    private void ensureFits(BufferedImage image, int frameBytes, int lsbDepth) {
        long capacity = capacityBytes(image, lsbDepth);
        if (frameBytes > capacity) {
            throw new InvalidSteganographyParameterException(
                    "Message is too large. This image can hold approximately "
                            + Math.max(0, capacity - HEADER_BYTES)
                            + " encrypted message bytes at LSB depth " + lsbDepth
            );
        }
    }

    private long capacityBytes(BufferedImage image, int lsbDepth) {
        return ((long) image.getWidth() * image.getHeight() * 3 * lsbDepth) / 8;
    }

    private void embedBytes(BufferedImage image, byte[] data, int lsbDepth) {
        int bitIndex = 0;
        int mask = (1 << lsbDepth) - 1;
        int totalBits = data.length * 8;
        for (int y = 0; y < image.getHeight() && bitIndex < totalBits; y++) {
            for (int x = 0; x < image.getWidth() && bitIndex < totalBits; x++) {
                int rgb = image.getRGB(x, y);
                int[] channels = {(rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF};
                for (int channel = 0; channel < 3 && bitIndex < totalBits; channel++) {
                    int count = Math.min(lsbDepth, totalBits - bitIndex);
                    int value = 0;
                    for (int bit = 0; bit < count; bit++) {
                        value = (value << 1) | readBit(data, bitIndex++);
                    }
                    value <<= lsbDepth - count;
                    channels[channel] = (channels[channel] & ~mask) | value;
                }
                image.setRGB(x, y, (rgb & 0xFF000000)
                        | (channels[0] << 16) | (channels[1] << 8) | channels[2]);
            }
        }
    }

    private byte[] extractBytes(BufferedImage image, int byteCount, int lsbDepth) {
        ensureFits(image, byteCount, lsbDepth);
        byte[] result = new byte[byteCount];
        int bitIndex = 0;
        int mask = (1 << lsbDepth) - 1;
        int totalBits = byteCount * 8;
        for (int y = 0; y < image.getHeight() && bitIndex < totalBits; y++) {
            for (int x = 0; x < image.getWidth() && bitIndex < totalBits; x++) {
                int rgb = image.getRGB(x, y);
                int[] channels = {(rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF};
                for (int channel = 0; channel < 3 && bitIndex < totalBits; channel++) {
                    int count = Math.min(lsbDepth, totalBits - bitIndex);
                    int value = channels[channel] & mask;
                    for (int bit = lsbDepth - 1; bit >= lsbDepth - count; bit--) {
                        result[bitIndex / 8] = (byte) ((result[bitIndex / 8] << 1)
                                | ((value >> bit) & 1));
                        bitIndex++;
                    }
                }
            }
        }
        return result;
    }

    private int readBit(byte[] bytes, int bitIndex) {
        return (bytes[bitIndex / 8] >> (7 - bitIndex % 8)) & 1;
    }

    private byte[] randomBytes(int length) {
        byte[] bytes = new byte[length];
        secureRandom.nextBytes(bytes);
        return bytes;
    }

    private BufferedImage copyToArgb(BufferedImage source) {
        BufferedImage copy = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                copy.setRGB(x, y, source.getRGB(x, y));
            }
        }
        return copy;
    }

    private String encodedFileName(String originalName) {
        String safeName = FileNameSanitizer.sanitize(originalName);
        int dot = safeName.lastIndexOf('.');
        String base = dot > 0 ? safeName.substring(0, dot) : safeName;
        return "encoded_" + base + ".png";
    }

    private record FrameMetadata(int ciphertextLength) {
    }
}
