package com.mycodethesaurus.pdfutils.controller;

import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.Map;

@RestController
@Slf4j
public class ThumbnailController {

    @PostMapping("/thumbnail")
    public ResponseEntity<Map<String, String>> getThumbnail(
            @RequestParam("file") MultipartFile file) {
        try {
            byte[] bytes = file.getBytes();
            try (PDDocument document = Loader.loadPDF(bytes)) {
                PDFRenderer renderer = new PDFRenderer(document);
                BufferedImage image = renderer.renderImageWithDPI(0, 72);
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                ImageIO.write(image, "PNG", baos);
                String base64 = Base64.getEncoder().encodeToString(baos.toByteArray());
                return ResponseEntity.ok(Map.of("image", base64));
            }
        } catch (Exception e) {
            log.warn("Failed to render thumbnail: {}", e.getMessage());
            return ResponseEntity.ok(Map.of("error", "Preview unavailable"));
        }
    }
}
