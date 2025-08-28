package com.mycodethesaurus.pdfutils.controller;

import com.mycodethesaurus.pdfutils.dto.PdfProcessingResponse;
import com.mycodethesaurus.pdfutils.exception.PdfProcessingException;
import com.mycodethesaurus.pdfutils.service.PdfUtilsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.file.Path;
import java.nio.file.Paths;

@Controller
@RequiredArgsConstructor
@Slf4j
public class PdfController {

  private final PdfUtilsService pdfUtilsService;

  /** Display the PDF upload form */
  @GetMapping("/")
  public String showUploadForm(Model model) {
    log.info("Displaying PDF upload form");
    return "index";
  }

  /** Handle PDF file upload and processing (encryption/decryption) */
  @PostMapping("/process")
  public String processPdf(
      @RequestParam("file") MultipartFile file,
      @RequestParam("password") String password,
      @RequestParam("operation") String operation,
      Model model,
      RedirectAttributes redirectAttributes) {

    log.info(
        "Received {} request for file: {}",
        operation,
        file.getOriginalFilename() != null ? file.getOriginalFilename() : "unknown");

    try {
      // Validate file
      if (file.isEmpty()) {
        model.addAttribute("error", "Please select a PDF file to upload");
        return "index";
      }

      // Validate password
      if (password == null || password.trim().isEmpty()) {
        model.addAttribute("error", "Password is required");
        return "index";
      }

      // Validate operation
      if (!"encrypt".equals(operation) && !"decrypt".equals(operation)) {
        model.addAttribute("error", "Invalid operation selected");
        return "index";
      }

      // Validate file type
      if (!pdfUtilsService.isValidPdf(file)) {
        model.addAttribute("error", "Please upload a valid PDF file");
        return "index";
      }

      // Check file size using configurable limit
      if (file.getSize() > pdfUtilsService.getMaxFileSizeBytes()) {
        model.addAttribute(
            "error", "File size must be less than " + pdfUtilsService.getMaxFileSizeMb() + "MB");
        return "index";
      }

      // Process the PDF based on operation
      PdfProcessingResponse response;
      if ("encrypt".equals(operation)) {
        response = pdfUtilsService.encryptPdf(file, password);
      } else {
        response = pdfUtilsService.decryptPdf(file, password);
      }

      if (response.isSuccess()) {
        log.info("PDF {} successful: {}", operation, response.getProcessedFileName());
        model.addAttribute("success", response.getMessage());
        model.addAttribute("originalFileName", response.getOriginalFileName());
        model.addAttribute("processedFileName", response.getProcessedFileName());
        model.addAttribute("filePath", response.getFilePath());
        model.addAttribute("operation", operation);
        return "success";
      } else {
        log.error("PDF {} failed: {}", operation, response.getMessage());
        model.addAttribute("error", response.getMessage());
        return "index";
      }

    } catch (PdfProcessingException e) {
      log.error("PDF {} exception: {}", operation, e.getMessage());
      model.addAttribute("error", e.getMessage());
      return "index";

    } catch (Exception e) {
      log.error("Unexpected error during PDF {}: {}", operation, e.getMessage(), e);
      model.addAttribute("error", "An unexpected error occurred. Please try again.");
      return "index";
    }
  }

  /** Handle file upload errors (e.g., file too large) */
  @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
  public String handleMaxUploadSizeExceeded(
      org.springframework.web.multipart.MaxUploadSizeExceededException ex, Model model) {

    log.error("File upload size exceeded: {}", ex.getMessage());
    model.addAttribute(
        "error",
        "File size exceeds the maximum allowed limit ("
            + pdfUtilsService.getMaxFileSizeMb()
            + "MB)");
    return "index";
  }

  /** API endpoint for programmatic access */
  @PostMapping("/api/process")
  @ResponseBody
  public PdfProcessingResponse processPdfApi(
      @RequestParam("file") MultipartFile file,
      @RequestParam("password") String password,
      @RequestParam("operation") String operation) {

    log.info(
        "API {} request for file: {}",
        operation,
        file.getOriginalFilename() != null ? file.getOriginalFilename() : "unknown");

    try {
      // Basic validation
      if (file.isEmpty()) {
        return PdfProcessingResponse.failure("No file provided");
      }

      if (password == null || password.trim().isEmpty()) {
        return PdfProcessingResponse.failure("Password is required");
      }

      if (!"encrypt".equals(operation) && !"decrypt".equals(operation)) {
        return PdfProcessingResponse.failure("Invalid operation");
      }

      if (!pdfUtilsService.isValidPdf(file)) {
        return PdfProcessingResponse.failure("Invalid PDF file");
      }

      if (file.getSize() > pdfUtilsService.getMaxFileSizeBytes()) {
        return PdfProcessingResponse.failure(
            "File size exceeds " + pdfUtilsService.getMaxFileSizeMb() + "MB limit");
      }

      if ("encrypt".equals(operation)) {
        return pdfUtilsService.encryptPdf(file, password);
      } else {
        return pdfUtilsService.decryptPdf(file, password);
      }

    } catch (PdfProcessingException e) {
      log.error("API PDF {} exception: {}", operation, e.getMessage());
      return PdfProcessingResponse.failure(e.getMessage());

    } catch (Exception e) {
      log.error("API unexpected error during PDF {}: {}", operation, e.getMessage(), e);
      return PdfProcessingResponse.failure("An unexpected error occurred");
    }
  }

  /** Download processed PDF file */
  @GetMapping("/download/{filename}")
  public ResponseEntity<Resource> downloadFile(@PathVariable String filename) {
    try {
      log.info("Download request for file: {}", filename);

      // Construct the file path
      Path filePath = Paths.get(pdfUtilsService.getDownloadsPath()).resolve(filename);
      Resource resource = new UrlResource(filePath.toUri());

      if (resource.exists() && resource.isReadable()) {
        log.info("File found and readable: {}", filename);

        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
            .header(HttpHeaders.CONTENT_TYPE, "application/pdf")
            .body(resource);
      } else {
        log.error("File not found or not readable: {}", filename);
        return ResponseEntity.notFound().build();
      }

    } catch (Exception e) {
      log.error("Error downloading file {}: {}", filename, e.getMessage());
      return ResponseEntity.internalServerError().build();
    }
  }
}
