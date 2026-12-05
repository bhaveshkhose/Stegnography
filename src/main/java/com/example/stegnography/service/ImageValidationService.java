
package com.example.stegnography.service;

import com.example.stegnography.response.ValidatedImage;
import com.example.stegnography.enums.SupportedImageFormat;
import com.example.stegnography.exception.InvalidImageException;
import com.example.stegnography.exception.UnsupportedImageFormatException;
import com.example.stegnography.utility.FileNameSanitizer;
import com.example.stegnography.utility.SteganographyConstants;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Iterator;

/**
 * Validates uploaded multipart images for existence, size, safe filenames,
 * actual magic-byte format (PNG, BMP, JPEG/JPG), and decodability.
 */
@Service
public class ImageValidationService {

    /**
     * Validates an uploaded image and returns the decoded {@link BufferedImage}.
     */
    public BufferedImage validateImage(MultipartFile file) {
        return validateAndRead(file).getImage();
    }

    /**
     * Validates an uploaded multipart image and returns the decoded image with verified metadata.
     */
    public ValidatedImage validateAndRead(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidImageException("Image file is empty or missing");
        }

        if (file.getSize() > SteganographyConstants.MAX_IMAGE_FILE_SIZE_BYTES) {
            throw new InvalidImageException("Image size must not exceed 10 MB");
        }

        String sanitizedFileName = FileNameSanitizer.sanitize(file.getOriginalFilename());
        String extension = FileNameSanitizer.extractExtension(sanitizedFileName);
        if (!extension.isEmpty() && !SupportedImageFormat.isAllowedExtension(extension)) {
            throw new UnsupportedImageFormatException(
                    "Unsupported file extension '." + extension + "'. Supported formats are PNG, BMP, and JPEG/JPG"
            );
        }

        try (ImageInputStream input = ImageIO.createImageInputStream(file.getInputStream())) {
            if (input == null) {
                throw new InvalidImageException("Unable to open image stream");
            }

            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new InvalidImageException("Uploaded file is not a valid image");
            }

            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                SupportedImageFormat format = SupportedImageFormat.fromImageReaderFormat(reader.getFormatName());

                BufferedImage image = reader.read(0);
                if (image == null || image.getWidth() <= 0 || image.getHeight() <= 0) {
                    throw new InvalidImageException("Unable to decode image");
                }

                return ValidatedImage.builder()
                        .image(image)
                        .format(format)
                        .sanitizedFileName(sanitizedFileName)
                        .mimeType(format.getMimeType())
                        .fileSizeBytes(file.getSize())
                        .build();
            } catch (UnsupportedImageFormatException ex) {
                throw ex;
            } catch (IOException | RuntimeException ex) {
                throw new InvalidImageException("Corrupted or unreadable image: " + ex.getMessage());
            } finally {
                reader.dispose();
            }
        } catch (IOException ex) {
            throw new InvalidImageException("Unable to read uploaded image: " + ex.getMessage());
        }
    }

    public double imageSizeBytes(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        double totalBit = (double) width * height * 24;
        return totalBit / (1024.0 * 1024);
    }

    public int characterLimit(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        int totalBit = width * height * SteganographyConstants.RGB_CHANNELS;
        return totalBit / 8;
    }
}
