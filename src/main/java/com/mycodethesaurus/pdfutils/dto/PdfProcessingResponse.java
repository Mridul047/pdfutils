package com.mycodethesaurus.pdfutils.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PdfProcessingResponse {
  private boolean success;
  private String message;
  private String filePath;
  private String originalFileName;
  private String processedFileName;

  public static PdfProcessingResponse success(
      String message, String filePath, String originalFileName, String processedFileName) {
    return new PdfProcessingResponse(true, message, filePath, originalFileName, processedFileName);
  }

  public static PdfProcessingResponse failure(String message) {
    return new PdfProcessingResponse(false, message, null, null, null);
  }
}
