package com.mycodethesaurus.pdfutils.service;

import com.mycodethesaurus.pdfutils.dto.PdfInfoResponse;
import com.mycodethesaurus.pdfutils.exception.PdfProcessingException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentInformation;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Calendar;

@Service
@Slf4j
@RequiredArgsConstructor
public class InfoService {

    private final PdfUtilsService pdfUtilsService;

    public PdfInfoResponse getInfo(MultipartFile file, String password) throws PdfProcessingException {
        if (!pdfUtilsService.isValidPdf(file)) {
            throw new PdfProcessingException("Please upload a valid PDF file");
        }

        try {
            byte[] bytes = file.getBytes();
            PDDocument document;

            if (password != null && !password.trim().isEmpty()) {
                document = Loader.loadPDF(bytes, password);
            } else {
                document = Loader.loadPDF(bytes);
            }

            try {
                PDDocumentInformation info = document.getDocumentInformation();
                String creationDate = null;
                Calendar cal = info.getCreationDate();
                if (cal != null) {
                    creationDate = String.format("%tF %tT", cal, cal);
                }

                return new PdfInfoResponse(
                        info.getTitle(),
                        info.getAuthor(),
                        info.getSubject(),
                        info.getCreator(),
                        document.getNumberOfPages(),
                        file.getSize(),
                        creationDate,
                        document.isEncrypted()
                );
            } finally {
                document.close();
            }

        } catch (InvalidPasswordException e) {
            throw new PdfProcessingException("Invalid password provided");
        } catch (IOException e) {
            log.error("IO error reading PDF info", e);
            throw new PdfProcessingException("Error reading PDF file", e);
        }
    }
}
