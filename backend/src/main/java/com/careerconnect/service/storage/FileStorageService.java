package com.careerconnect.service.storage;

import com.careerconnect.config.AppProperties;
import com.careerconnect.exception.BadRequestException;
import com.careerconnect.exception.ResourceNotFoundException;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "docx");
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "application/pdf",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    );

    private final Path uploadRoot;
    private final long maxFileSizeBytes;

    public FileStorageService(AppProperties appProperties) {
        this.uploadRoot = Paths.get(appProperties.getStorage().getUploadDir()).toAbsolutePath().normalize();
        this.maxFileSizeBytes = appProperties.getStorage().getMaxFileSizeBytes();
        try {
            Files.createDirectories(this.uploadRoot);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not initialize upload storage directory: " + uploadRoot, ex);
        }
    }

    public StoredFile storeResume(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please select a resume file to upload");
        }
        if (file.getSize() > maxFileSizeBytes) {
            throw new BadRequestException("Resume file size must not exceed 5 MB");
        }

        String rawName = StringUtils.cleanPath(file.getOriginalFilename() != null ? file.getOriginalFilename() : "resume.pdf");
        if (rawName.contains("..")) {
            throw new BadRequestException("Invalid filename");
        }

        String extension = extractExtension(rawName);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BadRequestException("Only PDF and DOCX resume files are allowed");
        }

        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase(Locale.ROOT) : "";
        if (!contentType.isBlank() && !ALLOWED_CONTENT_TYPES.contains(contentType)
                && !contentType.equals("application/octet-stream")) {
            throw new BadRequestException("Unsupported file content type. Upload a valid PDF or DOCX document.");
        }

        validateMagicBytes(file, extension);

        String storedFilename = UUID.randomUUID() + "." + extension;
        Path target = this.uploadRoot.resolve(storedFilename).normalize();
        if (!target.startsWith(this.uploadRoot)) {
            throw new BadRequestException("Invalid storage path");
        }

        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store uploaded resume", ex);
        }

        String normalizedMime = extension.equals("pdf")
                ? "application/pdf"
                : "application/vnd.openxmlformats-officedocument.wordprocessingml.document";

        return new StoredFile(sanitizeDisplayName(rawName), storedFilename, normalizedMime, file.getSize());
    }

    public Resource loadAsResource(String storedFilename) {
        Path filePath = this.uploadRoot.resolve(storedFilename).normalize();
        if (!filePath.startsWith(this.uploadRoot)) {
            throw new BadRequestException("Invalid file reference");
        }
        try {
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("Resume file not found on storage");
            }
            return resource;
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("Resume file not found");
        }
    }

    public void deleteQuietly(String storedFilename) {
        if (storedFilename == null || storedFilename.isBlank()) {
            return;
        }
        try {
            Path filePath = this.uploadRoot.resolve(storedFilename).normalize();
            if (filePath.startsWith(this.uploadRoot)) {
                Files.deleteIfExists(filePath);
            }
        } catch (IOException ignored) {
            // Best-effort cleanup
        }
    }

    private void validateMagicBytes(MultipartFile file, String extension) {
        byte[] header = new byte[4];
        try (InputStream in = file.getInputStream()) {
            int read = in.read(header);
            if (read < 4) {
                throw new BadRequestException("Uploaded file is corrupted or too small");
            }
        } catch (IOException ex) {
            throw new BadRequestException("Could not inspect uploaded file");
        }

        if (extension.equals("pdf")) {
            boolean isPdf = header[0] == 0x25 && header[1] == 0x50 && header[2] == 0x44 && header[3] == 0x46; // %PDF
            if (!isPdf) {
                throw new BadRequestException("File content does not match a valid PDF document");
            }
        } else if (extension.equals("docx")) {
            boolean isZip = header[0] == 0x50 && header[1] == 0x4B && header[2] == 0x03 && header[3] == 0x04; // PK..
            if (!isZip) {
                throw new BadRequestException("File content does not match a valid DOCX document");
            }
        }
    }

    private String extractExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) {
            return "";
        }
        return filename.substring(idx + 1).toLowerCase(Locale.ROOT);
    }

    private String sanitizeDisplayName(String filename) {
        String name = Paths.get(filename).getFileName().toString();
        name = name.replaceAll("[^a-zA-Z0-9._()\\- ]", "_");
        return name.length() > 200 ? name.substring(0, 200) : name;
    }

    public record StoredFile(String originalFilename, String storedFilename, String contentType, long fileSizeBytes) {}
}
