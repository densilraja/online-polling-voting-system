package com.raja.Backend.controller;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/admin/upload")
public class FileUploadController {

    // Allowed image types: extension -> expected Content-Type
    private static final Map<String, String> ALLOWED_TYPES = Map.of(
            ".jpg", "image/jpeg",
            ".jpeg", "image/jpeg",
            ".png", "image/png",
            ".gif", "image/gif",
            ".webp", "image/webp"
    );

    private final Path uploadDir;

    public FileUploadController(
            @Value("${app.upload.dir}") String uploadDir
    ) {
        this.uploadDir = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @PostMapping("/image")
    public ResponseEntity<?> uploadImage(
            @RequestParam("file") MultipartFile file
    ) throws IOException {

        if (file.isEmpty()) {
            return badRequest("File is empty");
        }

        // Only accept known image extensions
        String originalFilename = file.getOriginalFilename();
        String extension = originalFilename != null && originalFilename.contains(".")
                ? originalFilename.substring(originalFilename.lastIndexOf("."))
                        .toLowerCase(Locale.ROOT)
                : "";

        String expectedType = ALLOWED_TYPES.get(extension);
        if (expectedType == null) {
            return badRequest("Only JPG, PNG, GIF and WEBP images are allowed");
        }

        // The declared Content-Type must match the extension
        if (!expectedType.equals(file.getContentType())) {
            return badRequest("File type does not match its extension");
        }

        // And the file contents must actually look like that image type
        try (InputStream in = file.getInputStream()) {
            if (!hasImageSignature(in.readNBytes(12), extension)) {
                return badRequest("File content is not a valid image");
            }
        }

        Files.createDirectories(uploadDir);

        // Random name: the user-supplied filename is never used on disk
        String filename = UUID.randomUUID() + extension;
        Path filePath = uploadDir.resolve(filename).normalize();

        try (InputStream in = file.getInputStream()) {
            Files.copy(in, filePath);
        }

        // Build the public URL from the current request instead of
        // hard-coding localhost, so it works when deployed
        String fileUrl = ServletUriComponentsBuilder
                .fromCurrentContextPath()
                .path("/uploads/")
                .path(filename)
                .toUriString();

        return ResponseEntity.ok(fileUrl);
    }

    private ResponseEntity<Map<String, String>> badRequest(String message) {
        return ResponseEntity.badRequest().body(Map.of("message", message));
    }

    // Checks the "magic bytes" at the start of the file
    private boolean hasImageSignature(byte[] h, String extension) {
        return switch (extension) {
            case ".jpg", ".jpeg" -> h.length >= 3
                    && (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF;
            case ".png" -> h.length >= 8
                    && (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G';
            case ".gif" -> h.length >= 6
                    && h[0] == 'G' && h[1] == 'I' && h[2] == 'F' && h[3] == '8';
            case ".webp" -> h.length >= 12
                    && h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                    && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P';
            default -> false;
        };
    }
}
