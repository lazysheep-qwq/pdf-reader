package com.theninth.pdf_reader_mineru.controller;

import com.theninth.pdf_reader_mineru.service.ReportService;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

@RestController
@RequestMapping("/api/report")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) { this.reportService = reportService; }

    @PostMapping("/generate/{chatId}")
    public ResponseEntity<?> generate(@PathVariable("chatId") Integer chatId) {
        try {
            String md = reportService.generateReport(chatId);
            return ResponseEntity.ok(Map.of("chatId", chatId, "previewUrl", "/uploads/reports/chat_" + chatId + ".md"));
        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.status(500).body(Map.of("error", ex.getMessage()));
        }
    }

    @GetMapping("/{chatId}")
    public ResponseEntity<?> get(@PathVariable("chatId") Integer chatId) {
        try {
            String md = reportService.getReportContent(chatId);
            if (md == null) return ResponseEntity.status(404).body(Map.of("error", "not found"));
            return ResponseEntity.ok(Map.of("content", md));
        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.status(500).body(Map.of("error", ex.getMessage()));
        }
    }

    @PostMapping("/edit/{chatId}")
    public ResponseEntity<?> edit(@PathVariable("chatId") Integer chatId, @RequestBody Map<String,String> body) {
        try {
            String prompt = body.get("prompt");
            String md = reportService.editReport(chatId, prompt);
            return ResponseEntity.ok(Map.of("content", md));
        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.status(500).body(Map.of("error", ex.getMessage()));
        }
    }

    @GetMapping("/download/{chatId}")
    public ResponseEntity<?> download(@PathVariable("chatId") Integer chatId) {
        try {
            Path p = reportService.reportPathForChat(chatId);
            if (!Files.exists(p)) return ResponseEntity.status(404).body(Map.of("error", "not found"));
            byte[] data = Files.readAllBytes(p);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentDisposition(ContentDisposition.attachment().filename("report_chat_" + chatId + ".md").build());
            headers.setContentType(MediaType.parseMediaType("text/markdown"));
            return new ResponseEntity<>(data, headers, HttpStatus.OK);
        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.status(500).body(Map.of("error", ex.getMessage()));
        }
    }
}
