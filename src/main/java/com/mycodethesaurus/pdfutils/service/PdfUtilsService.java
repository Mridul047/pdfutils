package com.mycodethesaurus.pdfutils.service;

import com.mycodethesaurus.pdfutils.dto.PdfProcessingResponse;
import com.mycodethesaurus.pdfutils.exception.PdfProcessingException;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
@Slf4j
public class PdfUtilsService {

  @Value("${app.downloads.path:src/main/resources/downloads}")
  private String downloadsPath;

  @Value("${app.pdf.max-file-size-mb:50}")
  private int maxFileSizeMb;

  @Value("${app.pdf.encryption.key-length:128}")
  private int encryptionKeyLength;

  @Value("${app.pdf.timestamp-pattern:yyyyMMdd_HHmmss}")
  private String timestampPattern;

  /** Decrypt an encrypted PDF file */
  public PdfProcessingResponse decryptPdf(MultipartFile file, String password)
      throws PdfProcessingException {
    return processPdf(file, password, "decrypt");
  }

  /** Encrypt a PDF file with password protection */
  public PdfProcessingResponse encryptPdf(MultipartFile file, String password)
      throws PdfProcessingException {
    return processPdf(file, password, "encrypt");
  }

  /** Common PDF processing logic for both encryption and decryption */
  private PdfProcessingResponse processPdf(MultipartFile file, String password, String operation)
      throws PdfProcessingException {
    // Validate input
    validateInput(file, password);

    String originalFileName = file.getOriginalFilename();
    log.info("Attempting to {} PDF: {}", operation, originalFileName);

    // Create downloads directory if it doesn't exist
    Path downloadDir = createDownloadsDirectory();

    PDDocument document = null;
    try {
      byte[] pdfBytes = file.getBytes();

      if ("encrypt".equals(operation)) {
        document = processEncryption(pdfBytes, password, originalFileName);
      } else {
        document = processDecryption(pdfBytes, password, originalFileName);
      }

      // Generate unique filename and save
      String processedFileName = generateFileName(originalFileName, operation);
      Path outputPath = downloadDir.resolve(processedFileName);
      document.save(outputPath.toFile());

      log.info(
          "Successfully {} PDF: {} -> {}", operation + "ed", originalFileName, processedFileName);

      return PdfProcessingResponse.success(
          "PDF successfully "
              + operation
              + "ed"
              + (operation.equals("encrypt") ? " with password protection" : ""),
          outputPath.toString(),
          originalFileName,
          processedFileName);

    } catch (InvalidPasswordException e) {
      log.error("Invalid password for PDF: {}", originalFileName);
      throw new PdfProcessingException("Invalid password provided");

    } catch (IOException e) {
      log.error("IO error while processing PDF {}: {}", originalFileName, e.getMessage());
      throw new PdfProcessingException("Error processing PDF file: " + e.getMessage());

    } catch (Exception e) {
      log.error(
          "Unexpected error while {}ing PDF {}: {}", operation, originalFileName, e.getMessage());
      throw new PdfProcessingException("Unexpected error occurred: " + e.getMessage());

    } finally {
      closeDocument(document);
    }
  }

  /** Validate input parameters */
  private void validateInput(MultipartFile file, String password) throws PdfProcessingException {
    if (file == null || file.isEmpty()) {
      log.error("File is null or empty");
      throw new PdfProcessingException("No file provided");
    }

    if (password == null || password.trim().isEmpty()) {
      log.error("Password is null or empty");
      throw new PdfProcessingException("Password is required");
    }

    String originalFileName = file.getOriginalFilename();
    if (originalFileName == null || !originalFileName.toLowerCase().endsWith(".pdf")) {
      log.error("Invalid file type: {}", originalFileName);
      throw new PdfProcessingException("Only PDF files are allowed");
    }

    // Check file size using configurable limit
    long maxFileSizeBytes = (long) maxFileSizeMb * 1024 * 1024;
    if (file.getSize() > maxFileSizeBytes) {
      log.error("File size exceeds limit: {} bytes (max: {} MB)", file.getSize(), maxFileSizeMb);
      throw new PdfProcessingException(
          "File size exceeds the maximum allowed limit (" + maxFileSizeMb + "MB)");
    }
  }

  /** Create downloads directory if it doesn't exist */
  private Path createDownloadsDirectory() throws PdfProcessingException {
    Path downloadDir = Paths.get(downloadsPath);
    try {
      Files.createDirectories(downloadDir);
      return downloadDir;
    } catch (IOException e) {
      log.error("Failed to create downloads directory: {}", e.getMessage());
      throw new PdfProcessingException("Failed to create downloads directory: " + e.getMessage());
    }
  }

  /** Process PDF decryption */
  private PDDocument processDecryption(byte[] pdfBytes, String password, String fileName)
      throws IOException, PdfProcessingException {
    PDDocument document = Loader.loadPDF(pdfBytes, password);

    if (!document.isEncrypted()) {
      log.warn("PDF is not encrypted: {}", fileName);
      closeDocument(document);
      throw new PdfProcessingException("PDF file is not password protected");
    }

    // Remove all security from the PDF to make it unencrypted
    document.setAllSecurityToBeRemoved(true);
    return document;
  }

  /** Process PDF encryption */
  private PDDocument processEncryption(byte[] pdfBytes, String password, String fileName)
      throws IOException, PdfProcessingException {
    PDDocument document = Loader.loadPDF(pdfBytes);

    if (document.isEncrypted()) {
      log.warn("PDF is already encrypted: {}", fileName);
      closeDocument(document);
      throw new PdfProcessingException("PDF file is already password protected");
    }

    // Create access permission (allow all by default)
    AccessPermission accessPermission = new AccessPermission();

    // Create standard protection policy with configurable key length
    StandardProtectionPolicy spp =
        new StandardProtectionPolicy(password, password, accessPermission);
    spp.setEncryptionKeyLength(encryptionKeyLength);
    spp.setPermissions(accessPermission);

    // Apply protection to document
    document.protect(spp);
    return document;
  }

  /** Generate unique filename with timestamp */
  private String generateFileName(String originalFileName, String operation) {
    String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern(timestampPattern));
    String safeName = Paths.get(originalFileName).getFileName().toString();
    int dotIdx = safeName.lastIndexOf('.');
    String fileNameWithoutExt = dotIdx > 0 ? safeName.substring(0, dotIdx) : safeName;
    return fileNameWithoutExt + "_" + operation + "ed_" + timestamp + ".pdf";
  }

  /** Safely close PDF document */
  private void closeDocument(PDDocument document) {
    if (document != null) {
      try {
        document.close();
      } catch (IOException e) {
        log.warn("Error closing PDF document: {}", e.getMessage());
      }
    }
  }

  /** Validates if the uploaded file is a valid PDF */
  public boolean isValidPdf(MultipartFile file) {
    if (file == null || file.isEmpty()) {
      return false;
    }

    String filename = file.getOriginalFilename();
    if (filename == null) {
      return false;
    }

    // Check file extension
    if (!filename.toLowerCase().endsWith(".pdf")) {
      return false;
    }

    // Check MIME type
    String contentType = file.getContentType();
    return "application/pdf".equals(contentType);
  }

  /** Get the absolute path of downloads directory */
  public String getDownloadsPath() {
    return Paths.get(downloadsPath).toAbsolutePath().toString();
  }

  /** Get the maximum file size in bytes for validation */
  public long getMaxFileSizeBytes() {
    return (long) maxFileSizeMb * 1024 * 1024;
  }

  /** Get the maximum file size in MB for display */
  public int getMaxFileSizeMb() {
    return maxFileSizeMb;
  }
}
