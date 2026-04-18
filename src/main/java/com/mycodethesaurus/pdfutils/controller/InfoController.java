package com.mycodethesaurus.pdfutils.controller;

import com.mycodethesaurus.pdfutils.dto.PdfInfoResponse;
import com.mycodethesaurus.pdfutils.exception.PdfProcessingException;
import com.mycodethesaurus.pdfutils.service.InfoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Controller
@RequiredArgsConstructor
@Slf4j
public class InfoController {

    private final InfoService infoService;

    @GetMapping("/info")
    public String showInfoForm(Model model) {
        model.addAttribute("activePage", "info");
        return "info";
    }

    @PostMapping("/info")
    public String processInfo(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "password", required = false) String password,
            Model model) {

        model.addAttribute("activePage", "info");
        try {
            PdfInfoResponse info = infoService.getInfo(file, password);
            model.addAttribute("info", info);
        } catch (PdfProcessingException e) {
            model.addAttribute("error", e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected error getting PDF info: {}", e.getMessage(), e);
            model.addAttribute("error", "An unexpected error occurred. Please try again.");
        }
        return "info";
    }
}
