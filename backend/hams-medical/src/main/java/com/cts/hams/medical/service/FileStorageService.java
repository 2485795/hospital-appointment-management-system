package com.cts.hams.medical.service;

import com.cts.hams.medical.exception.FileStorageException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.*;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class FileStorageService {

    /** Allowed MIME → file-extension. Reject anything not in this map. */
    private static final Map<String, String> ALLOWED = Map.of(
            "application/pdf", ".pdf",
            "image/jpeg",      ".jpg",
            "image/png",       ".png"
    );

    /** Magic-number sniffing — defends against a client lying about Content-Type. */
    private static final byte[] MAGIC_PDF  = {0x25, 0x50, 0x44, 0x46};                // %PDF
    private static final byte[] MAGIC_PNG  = {(byte)0x89, 0x50, 0x4E, 0x47};
    private static final byte[] MAGIC_JPEG = {(byte)0xFF, (byte)0xD8, (byte)0xFF};

    private final Path uploadDir;
    private final long maxBytes;

    public FileStorageService(@Value("${file.upload-dir}") String uploadDirPath,
                              @Value("${file.max-size-bytes:10485760}") long maxBytes) {
        this.uploadDir = Paths.get(uploadDirPath).toAbsolutePath().normalize();
        this.maxBytes  = maxBytes;
        try {
            Files.createDirectories(this.uploadDir);
        } catch (IOException ex) {
            throw new FileStorageException("Could not create upload directory");
        }
    }

    public String storeFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new FileStorageException("Cannot store empty file");
        }
        if (file.getSize() > maxBytes) {
            throw new FileStorageException("File exceeds maximum allowed size");
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED.containsKey(contentType)) {
            throw new FileStorageException("File type not allowed");
        }

        // Sniff magic bytes to confirm content matches declared MIME
        byte[] head = readHead(file, 8);
        if (!magicMatches(contentType, head)) {
            throw new FileStorageException("File content does not match its declared type");
        }

        String safeExt = ALLOWED.get(contentType);
        String uniqueFilename = UUID.randomUUID() + safeExt;

        try {
            Path targetPath = this.uploadDir.resolve(uniqueFilename).normalize();
            // Ensure resolved path stays inside uploadDir
            if (!targetPath.startsWith(this.uploadDir)) {
                throw new FileStorageException("Invalid target path");
            }
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, targetPath, StandardCopyOption.REPLACE_EXISTING);
            }
            // Store only the safe filename — never a relative path that could be traversed
            return uniqueFilename;
        } catch (IOException ex) {
            throw new FileStorageException("Failed to store file");
        }
    }

    public Resource loadFileAsResource(String storedFilename) {
        try {
            // Strip any path components a caller may have managed to persist
            String safeName = StringUtils.cleanPath(
                    Paths.get(storedFilename).getFileName().toString());
            if (safeName.contains("..") || safeName.contains("/") || safeName.contains("\\")) {
                throw new FileStorageException("Invalid filename");
            }
            Path filePath = this.uploadDir.resolve(safeName).normalize();
            if (!filePath.startsWith(this.uploadDir)) {
                throw new FileStorageException("Invalid file path");
            }
            Resource resource = new UrlResource(filePath.toUri());
            if (resource.exists() && resource.isReadable()) return resource;
            throw new FileStorageException("File not found");
        } catch (MalformedURLException ex) {
            throw new FileStorageException("Malformed file URL");
        }
    }

    public void deleteFile(String storedFilename) {
        try {
            String safeName = StringUtils.cleanPath(
                    Paths.get(storedFilename).getFileName().toString());
            Path filePath = this.uploadDir.resolve(safeName).normalize();
            if (!filePath.startsWith(this.uploadDir)) {
                throw new FileStorageException("Invalid file path");
            }
            Files.deleteIfExists(filePath);
        } catch (IOException ex) {
            throw new FileStorageException("Failed to delete file");
        }
    }

    // ---- helpers ----

    private byte[] readHead(MultipartFile file, int n) {
        try (InputStream in = file.getInputStream()) {
            byte[] buf = new byte[n];
            int read = in.read(buf);
            if (read < 0) return new byte[0];
            byte[] out = new byte[read];
            System.arraycopy(buf, 0, out, 0, read);
            return out;
        } catch (IOException ex) {
            return new byte[0];
        }
    }

    private boolean magicMatches(String mime, byte[] head) {
        return switch (mime.toLowerCase(Locale.ROOT)) {
            case "application/pdf" -> startsWith(head, MAGIC_PDF);
            case "image/png"        -> startsWith(head, MAGIC_PNG);
            case "image/jpeg"       -> startsWith(head, MAGIC_JPEG);
            default -> false;
        };
    }

    private boolean startsWith(byte[] head, byte[] magic) {
        if (head.length < magic.length) return false;
        for (int i = 0; i < magic.length; i++) {
            if (head[i] != magic[i]) return false;
        }
        return true;
    }
}
