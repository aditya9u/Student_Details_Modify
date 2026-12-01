package com.academic.studentdetailsmodify.student.service;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Iterator;
import java.util.Locale;
import java.util.UUID;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import com.academic.studentdetailsmodify.common.InvalidRequestException;
import com.academic.studentdetailsmodify.common.ResourceNotFoundException;
import com.academic.studentdetailsmodify.common.PhotoStorageException;
import com.academic.studentdetailsmodify.student.dto.PhotoFile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class PhotoStorageService {

    private static final Logger LOGGER = LoggerFactory.getLogger(PhotoStorageService.class);
    private static final long MAX_IMAGE_PIXELS = 25_000_000L;
    private final Path storageRoot;

    public PhotoStorageService(@Value("${app.student-photo.storage-dir}") String storageDirectory) {
        this.storageRoot = Path.of(storageDirectory).toAbsolutePath().normalize();
    }

    public String store(MultipartFile upload) {
        if (upload == null || upload.isEmpty()) {
            throw new InvalidRequestException("Choose a non-empty PNG or JPEG image.");
        }
        if (upload.getSize() > 5L * 1024 * 1024) {
            throw new InvalidRequestException("The photograph must be 5 MB or smaller.");
        }

        try {
            byte[] content = upload.getBytes();
            ValidatedImage image = decodeImage(content);
            String filename = UUID.randomUUID() + "." + image.extension();
            Files.createDirectories(storageRoot);
            Path destination = resolveStoredPath(filename);
            Path temporary = Files.createTempFile(storageRoot, "student-photo-", ".tmp");
            try {
                Files.write(temporary, image.bytes());
                Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE);
            } finally {
                Files.deleteIfExists(temporary);
            }
            return filename;
        } catch (IOException exception) {
            throw new PhotoStorageException("The photograph could not be stored.", exception);
        }
    }

    public PhotoFile load(String storedFilename) {
        Path photoPath = resolveStoredPath(storedFilename);
        if (!Files.isRegularFile(photoPath)) {
            throw new ResourceNotFoundException("The photograph was not found.");
        }
        String contentType = storedFilename.toLowerCase(Locale.ROOT).endsWith(".png")
                ? "image/png"
                : "image/jpeg";
        return new PhotoFile(new FileSystemResource(photoPath), contentType);
    }

    public void delete(String storedFilename) {
        if (storedFilename == null || storedFilename.isBlank()) {
            return;
        }
        try {
            Files.deleteIfExists(resolveStoredPath(storedFilename));
        } catch (IOException | InvalidRequestException exception) {
            LOGGER.error("Unable to remove a replaced student photograph.", exception);
        }
    }

    private ValidatedImage decodeImage(byte[] content) throws IOException {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(content))) {
            if (input == null) {
                throw new InvalidRequestException("The uploaded file is not a supported image.");
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new InvalidRequestException("Only PNG and JPEG photographs are supported.");
            }

            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                String normalizedFormat = format.equals("jpg") ? "jpeg" : format;
                if (!normalizedFormat.equals("png") && !normalizedFormat.equals("jpeg")) {
                    throw new InvalidRequestException("Only PNG and JPEG photographs are supported.");
                }

                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0 || (long) width * height > MAX_IMAGE_PIXELS) {
                    throw new InvalidRequestException("The photograph dimensions are too large.");
                }

                BufferedImage decoded = reader.read(0);
                if (decoded == null) {
                    throw new InvalidRequestException("The uploaded file is not a readable image.");
                }
                ByteArrayOutputStream sanitized = new ByteArrayOutputStream();
                if (!ImageIO.write(decoded, normalizedFormat, sanitized)) {
                    throw new InvalidRequestException("The uploaded image could not be processed.");
                }
                return new ValidatedImage(normalizedFormat.equals("png") ? "png" : "jpg",
                        sanitized.toByteArray());
            } finally {
                reader.dispose();
            }
        }
    }

    private Path resolveStoredPath(String filename) {
        if (filename == null || filename.isBlank() || !Path.of(filename).getFileName().toString().equals(filename)) {
            throw new InvalidRequestException("The photograph path is invalid.");
        }
        Path resolved = storageRoot.resolve(filename).normalize();
        if (!resolved.startsWith(storageRoot)) {
            throw new InvalidRequestException("The photograph path is invalid.");
        }
        return resolved;
    }

    private record ValidatedImage(String extension, byte[] bytes) {
    }
}
