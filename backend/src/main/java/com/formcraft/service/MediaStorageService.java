package com.formcraft.service;

import com.formcraft.exception.ResourceNotFoundException;
import com.formcraft.exception.ValidationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Local disk storage service for uploaded header banners and background images.
 */
@Service
public class MediaStorageService {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/png",
            "image/jpeg",
            "image/jpg",
            "image/webp",
            "image/gif"
    );

    private static final Map<String, String> EXT_BY_TYPE = Map.of(
            "image/png", ".png",
            "image/jpeg", ".jpg",
            "image/jpg", ".jpg",
            "image/webp", ".webp",
            "image/gif", ".gif"
    );

    private final Path uploadRoot;

    public MediaStorageService(@Value("${app.upload.dir:uploads}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public StoredMedia storeImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ValidationException("Please select an image file to upload.");
        }
        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase() : "";
        if (!ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new ValidationException("Only PNG, JPEG, WEBP, or GIF images are supported.");
        }

        String extension = EXT_BY_TYPE.getOrDefault(contentType, ".png");
        String filename = UUID.randomUUID() + extension;

        try {
            Files.createDirectories(uploadRoot);
            Path destination = uploadRoot.resolve(filename).normalize();
            if (!destination.startsWith(uploadRoot)) {
                throw new ValidationException("Invalid upload path.");
            }
            Files.copy(file.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);
            return new StoredMedia(filename, "/api/media/" + filename, contentType, file.getSize());
        } catch (IOException e) {
            throw new IllegalStateException("Failed to store uploaded image", e);
        }
    }

    public Resource loadAsResource(String filename) {
        if (filename == null || filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            throw new ResourceNotFoundException("Media file not found");
        }
        try {
            Path filePath = uploadRoot.resolve(filename).normalize();
            if (!filePath.startsWith(uploadRoot) || !Files.exists(filePath)) {
                throw new ResourceNotFoundException("Media file not found: " + filename);
            }
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("Media file is not readable: " + filename);
            }
            return resource;
        } catch (MalformedURLException e) {
            throw new ResourceNotFoundException("Invalid media file path");
        }
    }

    public record StoredMedia(String filename, String url, String contentType, long size) {
    }
}
