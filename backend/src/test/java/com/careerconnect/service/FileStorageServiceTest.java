package com.careerconnect.service;

import com.careerconnect.config.AppProperties;
import com.careerconnect.exception.BadRequestException;
import com.careerconnect.service.storage.FileStorageService;
import com.careerconnect.service.storage.FileStorageService.StoredFile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileStorageServiceTest {

    @TempDir
    Path tempDir;

    private FileStorageService storage;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.getStorage().setUploadDir(tempDir.toString());
        storage = new FileStorageService(props);
    }

    @Test
    void storesValidPdfWithMagicBytes() {
        byte[] content = "%PDF-1.7 sample resume content".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile("file", "resume.pdf", "application/pdf", content);

        StoredFile stored = storage.storeResume(file);

        assertThat(stored.storedFilename()).endsWith(".pdf");
        assertThat(stored.contentType()).isEqualTo("application/pdf");
        assertThat(storage.loadAsResource(stored.storedFilename()).exists()).isTrue();
    }

    @Test
    void rejectsSpoofedPdfContent() {
        byte[] fake = "not really a pdf".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile("file", "fake.pdf", "application/pdf", fake);

        assertThatThrownBy(() -> storage.storeResume(file))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("PDF");
    }

    @Test
    void rejectsDisallowedExtension() {
        MockMultipartFile exe = new MockMultipartFile("file", "virus.exe", "application/octet-stream", new byte[]{1, 2, 3, 4});

        assertThatThrownBy(() -> storage.storeResume(exe))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("PDF and DOCX");
    }
}
