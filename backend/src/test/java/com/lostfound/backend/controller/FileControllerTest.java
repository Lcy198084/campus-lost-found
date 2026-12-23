package com.lostfound.backend.controller;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.lostfound.backend.common.BusinessException;
import com.lostfound.backend.config.AppProperties;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

class FileControllerTest {

    private static final byte[] PNG = new byte[] {
            (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0
    };

    @TempDir
    Path tempDir;

    private FileController controller() {
        AppProperties properties = new AppProperties();
        properties.getUpload().setDir(tempDir.toString());
        return new FileController(properties);
    }

    @Test
    void uploadPngSavesFileAndReturnsUrl() throws Exception {
        FileController controller = controller();
        var result = controller.upload(new MockMultipartFile("file", "photo.png", "image/png", PNG));

        String url = result.data().get("url");
        assertNotNull(url);
        assertTrue(url.startsWith("/uploads/"));
        assertTrue(url.endsWith(".png"));
        String filename = url.substring("/uploads/".length());
        assertTrue(Files.exists(tempDir.resolve(filename)));
    }

    @Test
    void rejectsNonImageAndEmptyFile() {
        FileController controller = controller();
        assertThrows(BusinessException.class, () -> controller.upload(
                new MockMultipartFile("file", "a.txt", "text/plain", "hello".getBytes())));
        assertThrows(BusinessException.class, () -> controller.upload(
                new MockMultipartFile("file", "a.png", "image/png", new byte[0])));
    }
}
