package com.mycodethesaurus.pdfutils.service;

import com.mycodethesaurus.pdfutils.dto.PdfProcessingResponse;
import com.mycodethesaurus.pdfutils.exception.PdfProcessingException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.multipdf.PDFMergerUtility;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class MergeService {

    private final PdfUtilsService pdfUtilsService;

    @Value("${app.pdf.merge.max-files:10}")
    private int maxFiles;

    public PdfProcessingResponse mergePdfs(List<MultipartFile> files) throws PdfProcessingException {
        if (files == null || files.size() < 2) {
            throw new PdfProcessingException("Please select at least 2 files to merge");
        }
        if (files.size() > maxFiles) {
            throw new PdfProcessingException("Cannot merge more than " + maxFiles + " files at once");
        }

        for (MultipartFile file : files) {
            if (!pdfUtilsService.isValidPdf(file)) {
                String name = file.getOriginalFilename() != null ? file.getOriginalFilename() : "unknown";
                throw new PdfProcessingException("Invalid PDF file: " + name);
            }
        }

        List<PDDocument> sources = new ArrayList<>();
        try {
            for (MultipartFile file : files) {
                String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "unknown";
                String safeName = Paths.get(originalName).getFileName().toString();
                PDDocument doc;
                try {
                    doc = Loader.loadPDF(file.getBytes());
                } catch (InvalidPasswordException e) {
                    throw new PdfProcessingException(
                            "File '" + safeName + "' is password protected. Please decrypt it first.");
                }
                if (doc.isEncrypted()) {
                    doc.close();
                    throw new PdfProcessingException(
                            "File '" + safeName + "' is password protected. Please decrypt it first.");
                }
                sources.add(doc);
            }

            PDFMergerUtility merger = new PDFMergerUtility();
            try (PDDocument merged = new PDDocument()) {
                for (PDDocument src : sources) {
                    merger.appendDocument(merged, src);
                }

                String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
                String outputFileName = "merged_" + timestamp + ".pdf";
                Path downloadDir = Paths.get(pdfUtilsService.getDownloadsPath());
                Files.createDirectories(downloadDir);
                Path outputPath = downloadDir.resolve(outputFileName);
                merged.save(outputPath.toFile());

                log.info("Merged {} PDFs into {}", files.size(), outputFileName);
                return PdfProcessingResponse.success(
                        "PDFs merged successfully",
                        outputPath.toString(),
                        files.stream().map(MultipartFile::getOriginalFilename)
                             .reduce((a, b) -> a + ", " + b).orElse(""),
                        outputFileName);
            }

        } catch (PdfProcessingException e) {
            throw e;
        } catch (IOException e) {
            log.error("IO error merging PDFs", e);
            throw new PdfProcessingException("Error merging PDF files", e);
        } finally {
            for (PDDocument doc : sources) {
                try { doc.close(); } catch (IOException ignored) {}
            }
        }
    }
}
