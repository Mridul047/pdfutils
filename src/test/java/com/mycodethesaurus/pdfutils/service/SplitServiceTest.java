package com.mycodethesaurus.pdfutils.service;

import com.mycodethesaurus.pdfutils.TestPdfHelper;
import com.mycodethesaurus.pdfutils.dto.PdfProcessingResponse;
import com.mycodethesaurus.pdfutils.exception.PdfProcessingException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.zip.ZipInputStream;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
class SplitServiceTest {

    @Autowired
    private SplitService splitService;

    @Autowired
    private PdfUtilsService pdfUtilsService;

    @AfterEach
    void cleanup() throws IOException {
        Path dir = Paths.get(pdfUtilsService.getDownloadsPath());
        if (Files.exists(dir)) {
            try (var stream = Files.newDirectoryStream(dir, "test_*")) {
                for (Path p : stream) Files.deleteIfExists(p);
            }
        }
    }

    @Test
    void splitByRange_validRange_producesCorrectPageCount() throws Exception {
        MockMultipartFile file = TestPdfHelper.createPdf("test.pdf", 5);
        PdfProcessingResponse result = splitService.splitByRange(file, 2, 4);

        assertThat(result.isSuccess()).isTrue();
        Path output = Paths.get(pdfUtilsService.getDownloadsPath(), result.getProcessedFileName());
        try (PDDocument doc = Loader.loadPDF(output.toFile())) {
            assertThat(doc.getNumberOfPages()).isEqualTo(3);
        }
        Files.deleteIfExists(output);
    }

    @Test
    void splitByRange_outOfBoundsPage_throwsException() throws Exception {
        MockMultipartFile file = TestPdfHelper.createPdf("test.pdf", 3);
        assertThatThrownBy(() -> splitService.splitByRange(file, 2, 5))
                .isInstanceOf(PdfProcessingException.class)
                .hasMessageContaining("out of bounds");
    }

    @Test
    void splitByRange_fromGreaterThanTo_throwsException() throws Exception {
        MockMultipartFile file = TestPdfHelper.createPdf("test.pdf", 5);
        assertThatThrownBy(() -> splitService.splitByRange(file, 4, 2))
                .isInstanceOf(PdfProcessingException.class);
    }

    @Test
    void splitAllPages_threePagPdf_producesZipWithThreeEntries() throws Exception {
        MockMultipartFile file = TestPdfHelper.createPdf("test.pdf", 3);
        PdfProcessingResponse result = splitService.splitAllPages(file);

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getProcessedFileName()).endsWith(".zip");

        Path zipPath = Paths.get(pdfUtilsService.getDownloadsPath(), result.getProcessedFileName());
        int entryCount = 0;
        try (ZipInputStream zis = new ZipInputStream(Files.newInputStream(zipPath))) {
            while (zis.getNextEntry() != null) entryCount++;
        }
        assertThat(entryCount).isEqualTo(3);
        Files.deleteIfExists(zipPath);
    }
}
