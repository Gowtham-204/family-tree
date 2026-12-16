package com.kinleaf.familytree.service;

import com.kinleaf.familytree.config.AppProperties;
import com.kinleaf.familytree.exception.BadRequestException;
import com.kinleaf.familytree.exception.NotFoundException;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Service
public class PhotoStorageService {

    private static final long MAX_PHOTO_BYTES = 2L * 1024L * 1024L;
    private static final int MAX_DIMENSION = 1024;

    private final Path uploadRoot;

    public PhotoStorageService(AppProperties appProperties) {
        this.uploadRoot = Paths.get(appProperties.getUploadDir()).toAbsolutePath().normalize();
    }

    @PostConstruct
    void ensureDir() throws IOException {
        Files.createDirectories(uploadRoot);
    }

    public record StoredPhoto(String filename, String contentType) {}

    public StoredPhoto storeSafePhoto(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please select an image file to upload.");
        }
        if (file.getSize() > MAX_PHOTO_BYTES) {
            throw new BadRequestException("Photo must be 2 MB or smaller.");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new BadRequestException("Could not read uploaded file.");
        }

        if (bytes.length > MAX_PHOTO_BYTES) {
            throw new BadRequestException("Photo must be 2 MB or smaller.");
        }

        String detectedFormat = detectImageFormat(bytes);
        if (detectedFormat == null) {
            throw new BadRequestException("Only valid JPEG or PNG images are supported.");
        }

        try {
            BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(bytes));
            if (decoded == null || decoded.getWidth() <= 0 || decoded.getHeight() <= 0) {
                throw new BadRequestException("Invalid or corrupted image file.");
            }
            if (decoded.getWidth() > 6000 || decoded.getHeight() > 6000) {
                throw new BadRequestException("Image dimensions are too large.");
            }

            BufferedImage sanitized = resizeAndStripMetadata(decoded, "jpg".equals(detectedFormat));
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            String extension = "jpg".equals(detectedFormat) ? "jpg" : "png";
            String contentType = "jpg".equals(detectedFormat) ? "image/jpeg" : "image/png";
            ImageIO.write(sanitized, extension, out);

            String randomName = UUID.randomUUID() + "." + extension;
            Path target = resolveSafePath(randomName);
            Files.createDirectories(uploadRoot);
            Files.write(target, out.toByteArray());
            return new StoredPhoto(randomName, contentType);
        } catch (BadRequestException e) {
            throw e;
        } catch (Exception e) {
            throw new BadRequestException("Could not process uploaded image.");
        }
    }

    public byte[] loadPhotoBytes(String filename) {
        if (filename == null || filename.isBlank()) {
            throw new NotFoundException("Photo not found.");
        }
        try {
            Path target = resolveSafePath(filename);
            if (!Files.exists(target) || !Files.isRegularFile(target)) {
                throw new NotFoundException("Photo not found.");
            }
            return Files.readAllBytes(target);
        } catch (NotFoundException e) {
            throw e;
        } catch (IOException e) {
            throw new NotFoundException("Photo not found.");
        }
    }

    public void deleteQuietly(String filename) {
        if (filename == null || filename.isBlank()) return;
        try {
            Path target = resolveSafePath(filename);
            Files.deleteIfExists(target);
        } catch (Exception ignored) {
        }
    }

    private Path resolveSafePath(String filename) {
        // Strip any directory components and enforce containment under uploadRoot
        String safeName = Paths.get(filename).getFileName().toString();
        Path resolved = uploadRoot.resolve(safeName).normalize();
        if (!resolved.startsWith(uploadRoot)) {
            throw new BadRequestException("Invalid file path.");
        }
        return resolved;
    }

    private String detectImageFormat(byte[] bytes) {
        if (bytes.length < 8) return null;
        // PNG magic: 89 50 4E 47 0D 0A 1A 0A
        if ((bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47
                && bytes[4] == 0x0D && bytes[5] == 0x0A && bytes[6] == 0x1A && bytes[7] == 0x0A) {
            return "png";
        }
        // JPEG magic: FF D8 FF
        if ((bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        return null;
    }

    private BufferedImage resizeAndStripMetadata(BufferedImage src, boolean opaqueForJpeg) {
        int w = src.getWidth();
        int h = src.getHeight();
        double scale = Math.min(1.0, (double) MAX_DIMENSION / Math.max(w, h));
        int newW = Math.max(1, (int) Math.round(w * scale));
        int newH = Math.max(1, (int) Math.round(h * scale));

        int imageType = opaqueForJpeg ? BufferedImage.TYPE_INT_RGB : BufferedImage.TYPE_INT_ARGB;
        BufferedImage copy = new BufferedImage(newW, newH, imageType);
        Graphics2D g2d = copy.createGraphics();
        if (opaqueForJpeg) {
            g2d.setColor(java.awt.Color.WHITE);
            g2d.fillRect(0, 0, newW, newH);
        }
        g2d.drawImage(src, 0, 0, newW, newH, null);
        g2d.dispose();
        return copy;
    }
}
