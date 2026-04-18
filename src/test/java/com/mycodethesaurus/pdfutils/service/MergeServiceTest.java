package com.mycodethesaurus.pdfutils.service;

import com.mycodethesaurus.pdfutils.TestPdfHelper;
import com.mycodethesaurus.pdfutils.dto.PdfProcessingResponse;
import com.mycodethesaurus.pdfutils.exception.PdfProcessingException;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
class MergeServiceTest {

    @Autowired
    private MergeService mergeService;

    @Autowired
    private PdfUtilsService pdfUtilsService;

    @AfterEach
    void cleanup() throws IOException {
        Path dir = Paths.get(pdfUtilsService.getDownloadsPath());
        if (Files.exists(dir)) {
            try (var stream = Files.newDirectoryStream(dir, "merged_*.pdf")) {
                for (Path p : stream) Files.deleteIfExists(p);
            }
        }
    }

    @Test
    void merge_twoValidPdfs_outputFileIsCreated() throws Exception {
        MockMultipartFile f1 = TestPdfHelper.createPdf("a.pdf", 2);
        MockMultipartFile f2 = TestPdfHelper.createPdf("b.pdf", 3);

        PdfProcessingResponse result = mergeService.mergePdfs(List.of(f1, f2));

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getProcessedFileName()).startsWith("merged_");
        Path output = Paths.get(pdfUtilsService.getDownloadsPath(), result.getProcessedFileName());
        assertThat(Files.exists(output)).isTrue();
    }

    @Test
    void merge_singleFile_throwsException() throws Exception {
        MockMultipartFile f1 = TestPdfHelper.createPdf("a.pdf", 1);
        assertThatThrownBy(() -> mergeService.mergePdfs(List.of(f1)))
                .isInstanceOf(PdfProcessingException.class)
                .hasMessageContaining("at least 2");
    }

    @Test
    void merge_emptyList_throwsException() {
        assertThatThrownBy(() -> mergeService.mergePdfs(List.of()))
                .isInstanceOf(PdfProcessingException.class)
                .hasMessageContaining("at least 2");
    }

    @Test
    void merge_encryptedFile_throwsExceptionNamingTheFile() throws Exception {
        MockMultipartFile f1 = TestPdfHelper.createPdf("clean.pdf", 1);
        MockMultipartFile f2 = TestPdfHelper.createEncryptedPdf("locked.pdf", "pass");
        assertThatThrownBy(() -> mergeService.mergePdfs(List.of(f1, f2)))
                .isInstanceOf(PdfProcessingException.class)
                .hasMessageContaining("locked.pdf");
    }
}
