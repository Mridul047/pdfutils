package com.mycodethesaurus.pdfutils.service;

import com.mycodethesaurus.pdfutils.dto.PdfProcessingResponse;
import com.mycodethesaurus.pdfutils.exception.PdfProcessingException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.multipdf.Splitter;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.zip.*;

@Service
@Slf4j
@RequiredArgsConstructor
public class SplitService {

    private final PdfUtilsService pdfUtilsService;

    public PdfProcessingResponse splitByRange(MultipartFile file, int fromPage, int toPage)
            throws PdfProcessingException {

        if (!pdfUtilsService.isValidPdf(file)) {
            throw new PdfProcessingException("Please upload a valid PDF file");
        }

        try {
            byte[] bytes = file.getBytes();
            try (PDDocument source = Loader.loadPDF(bytes)) {
                int totalPages = source.getNumberOfPages();

                if (fromPage < 1 || toPage > totalPages || fromPage > toPage) {
                    throw new PdfProcessingException(
                            "Page range " + fromPage + "-" + toPage +
                            " is out of bounds for a " + totalPages + "-page document");
                }

                Splitter splitter = new Splitter();
                splitter.setStartPage(fromPage);
                splitter.setEndPage(toPage);
                splitter.setSplitAtPage(toPage - fromPage + 1);
                List<PDDocument> parts = splitter.split(source);

                try (PDDocument rangeDoc = parts.get(0)) {
                    String safeName = Paths.get(file.getOriginalFilename() != null
                            ? file.getOriginalFilename() : "document").getFileName().toString();
                    String base = safeName.contains(".")
                            ? safeName.substring(0, safeName.lastIndexOf('.')) : safeName;
                    String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
                    String outputFileName = base + "_pages_" + fromPage + "-" + toPage + "_" + timestamp + ".pdf";

                    Path downloadDir = Paths.get(pdfUtilsService.getDownloadsPath());
                    Files.createDirectories(downloadDir);
                    Path outputPath = downloadDir.resolve(outputFileName);
                    rangeDoc.save(outputPath.toFile());

                    // close remaining parts (if any)
                    for (int i = 1; i < parts.size(); i++) {
                        try { parts.get(i).close(); } catch (IOException ignored) {}
                    }

                    log.info("Split range {}-{} from {} -> {}", fromPage, toPage, safeName, outputFileName);
                    return PdfProcessingResponse.success(
                            "Pages " + fromPage + "-" + toPage + " extracted successfully",
                            outputPath.toString(), safeName, outputFileName);
                }
            }
        } catch (PdfProcessingException e) {
            throw e;
        } catch (IOException e) {
            log.error("IO error splitting PDF", e);
            throw new PdfProcessingException("Error splitting PDF file", e);
        }
    }

    public PdfProcessingResponse splitAllPages(MultipartFile file) throws PdfProcessingException {
        if (!pdfUtilsService.isValidPdf(file)) {
            throw new PdfProcessingException("Please upload a valid PDF file");
        }

        try {
            byte[] bytes = file.getBytes();
            try (PDDocument source = Loader.loadPDF(bytes)) {
                String safeName = Paths.get(file.getOriginalFilename() != null
                        ? file.getOriginalFilename() : "document").getFileName().toString();
                String base = safeName.contains(".")
                        ? safeName.substring(0, safeName.lastIndexOf('.')) : safeName;
                String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));

                Splitter splitter = new Splitter();
                splitter.setSplitAtPage(1);
                List<PDDocument> pages = splitter.split(source);

                Path downloadDir = Paths.get(pdfUtilsService.getDownloadsPath());
                Files.createDirectories(downloadDir);
                String zipFileName = base + "_split_" + timestamp + ".zip";
                Path zipPath = downloadDir.resolve(zipFileName);

                try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(zipPath))) {
                    for (int i = 0; i < pages.size(); i++) {
                        String entryName = base + "_page_" + (i + 1) + "_" + timestamp + ".pdf";
                        ByteArrayOutputStream baos = new ByteArrayOutputStream();
                        pages.get(i).save(baos);
                        zos.putNextEntry(new ZipEntry(entryName));
                        zos.write(baos.toByteArray());
                        zos.closeEntry();
                    }
                } finally {
                    for (PDDocument p : pages) {
                        try { p.close(); } catch (IOException ignored) {}
                    }
                }

                log.info("Split {} into {} pages -> {}", safeName, pages.size(), zipFileName);
                return PdfProcessingResponse.success(
                        "Split into " + pages.size() + " pages successfully",
                        zipPath.toString(), safeName, zipFileName);
            }
        } catch (IOException e) {
            log.error("IO error splitting PDF", e);
            throw new PdfProcessingException("Error splitting PDF file", e);
        }
    }
}
