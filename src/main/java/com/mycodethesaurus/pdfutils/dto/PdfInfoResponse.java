package com.mycodethesaurus.pdfutils.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PdfInfoResponse {
    private String title;
    private String author;
    private String subject;
    private String creator;
    private int pageCount;
    private long fileSizeBytes;
    private String creationDate;
    private boolean encrypted;
}
