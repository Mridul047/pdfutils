package com.mycodethesaurus.pdfutils.service;

import com.mycodethesaurus.pdfutils.TestPdfHelper;
import com.mycodethesaurus.pdfutils.dto.PdfInfoResponse;
import com.mycodethesaurus.pdfutils.exception.PdfProcessingException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
class InfoServiceTest {

    @Autowired
    private InfoService infoService;

    @Test
    void getInfo_validPdf_returnsCorrectPageCount() throws Exception {
        MockMultipartFile file = TestPdfHelper.createPdf("test.pdf", 3);
        PdfInfoResponse info = infoService.getInfo(file, null);
        assertThat(info.getPageCount()).isEqualTo(3);
        assertThat(info.isEncrypted()).isFalse();
    }

    @Test
    void getInfo_encryptedPdfWithCorrectPassword_succeeds() throws Exception {
        MockMultipartFile file = TestPdfHelper.createEncryptedPdf("encrypted.pdf", "secret");
        PdfInfoResponse info = infoService.getInfo(file, "secret");
        assertThat(info.getPageCount()).isEqualTo(1);
        assertThat(info.isEncrypted()).isTrue();
    }

    @Test
    void getInfo_encryptedPdfWithWrongPassword_throwsException() throws Exception {
        MockMultipartFile file = TestPdfHelper.createEncryptedPdf("encrypted.pdf", "secret");
        assertThatThrownBy(() -> infoService.getInfo(file, "wrong"))
                .isInstanceOf(PdfProcessingException.class)
                .hasMessageContaining("Invalid password");
    }

    @Test
    void getInfo_encryptedPdfWithNoPassword_throwsException() throws Exception {
        MockMultipartFile file = TestPdfHelper.createEncryptedPdf("encrypted.pdf", "secret");
        assertThatThrownBy(() -> infoService.getInfo(file, null))
                .isInstanceOf(PdfProcessingException.class);
    }

    @Test
    void getInfo_invalidFile_throwsException() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "test.txt",
                "text/plain", "not a pdf".getBytes());
        assertThatThrownBy(() -> infoService.getInfo(file, null))
                .isInstanceOf(PdfProcessingException.class);
    }
}
