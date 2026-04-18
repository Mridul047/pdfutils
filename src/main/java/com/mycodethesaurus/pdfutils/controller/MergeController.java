package com.mycodethesaurus.pdfutils.controller;

import com.mycodethesaurus.pdfutils.dto.PdfProcessingResponse;
import com.mycodethesaurus.pdfutils.exception.PdfProcessingException;
import com.mycodethesaurus.pdfutils.service.MergeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Controller
@RequiredArgsConstructor
@Slf4j
public class MergeController {

    private final MergeService mergeService;

    @GetMapping("/merge")
    public String showMergeForm(Model model) {
        model.addAttribute("activePage", "merge");
        return "merge";
    }

    @PostMapping("/merge")
    public String processMerge(
            @RequestParam("files") List<MultipartFile> files,
            Model model) {

        model.addAttribute("activePage", "merge");
        try {
            PdfProcessingResponse response = mergeService.mergePdfs(files);
            if (response.isSuccess()) {
                model.addAttribute("success", response.getMessage());
                model.addAttribute("originalFileName", response.getOriginalFileName());
                model.addAttribute("processedFileName", response.getProcessedFileName());
                model.addAttribute("operation", "merge");
                return "success";
            }
            model.addAttribute("error", response.getMessage());
        } catch (PdfProcessingException e) {
            model.addAttribute("error", e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected error during merge: {}", e.getMessage(), e);
            model.addAttribute("error", "An unexpected error occurred. Please try again.");
        }
        return "merge";
    }
}
