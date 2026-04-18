package com.mycodethesaurus.pdfutils.controller;

import com.mycodethesaurus.pdfutils.dto.PdfProcessingResponse;
import com.mycodethesaurus.pdfutils.exception.PdfProcessingException;
import com.mycodethesaurus.pdfutils.service.SplitService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Controller
@RequiredArgsConstructor
@Slf4j
public class SplitController {

    private final SplitService splitService;

    @GetMapping("/split")
    public String showSplitForm(Model model) {
        model.addAttribute("activePage", "split");
        return "split";
    }

    @PostMapping("/split")
    public String processSplit(
            @RequestParam("file") MultipartFile file,
            @RequestParam("mode") String mode,
            @RequestParam(value = "fromPage", required = false, defaultValue = "1") int fromPage,
            @RequestParam(value = "toPage", required = false, defaultValue = "1") int toPage,
            Model model) {

        model.addAttribute("activePage", "split");
        try {
            PdfProcessingResponse response;
            if ("range".equals(mode)) {
                response = splitService.splitByRange(file, fromPage, toPage);
            } else {
                response = splitService.splitAllPages(file);
            }

            if (response.isSuccess()) {
                model.addAttribute("success", response.getMessage());
                model.addAttribute("originalFileName", response.getOriginalFileName());
                model.addAttribute("processedFileName", response.getProcessedFileName());
                model.addAttribute("operation", "split");
                return "success";
            }
            model.addAttribute("error", response.getMessage());
        } catch (PdfProcessingException e) {
            model.addAttribute("error", e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected error during split: {}", e.getMessage(), e);
            model.addAttribute("error", "An unexpected error occurred. Please try again.");
        }
        return "split";
    }
}
