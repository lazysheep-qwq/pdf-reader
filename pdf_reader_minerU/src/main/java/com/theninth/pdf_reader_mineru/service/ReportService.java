package com.theninth.pdf_reader_mineru.service;

import com.theninth.pdf_reader_mineru.entity.ChatSession;
import com.theninth.pdf_reader_mineru.repository.ChatSessionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.file.*;
import java.io.IOException;
import java.util.*;

@Service
public class ReportService {

    private final Path reportRoot;
    private final ChatSessionRepository chatSessionRepository;
    private final LlmService llmService; // call LLM to generate/modify report
    private final PdfService pdfService;

    public ReportService(ChatSessionRepository chatSessionRepository,
                         LlmService llmService,
                         PdfService pdfService,
                         @Value("${app.file.upload-dir:./uploads}") String uploadDir) {
        this.chatSessionRepository = chatSessionRepository;
        this.llmService = llmService;
        this.pdfService = pdfService;
        this.reportRoot = Paths.get(uploadDir).toAbsolutePath().normalize().resolve("reports");
        try { Files.createDirectories(reportRoot); } catch (IOException ignored) {}
    }

    public Path reportPathForChat(Integer chatId) {
        return reportRoot.resolve("chat_" + chatId + ".md");
    }

    // Generate report for chat session: read corresponding PDF markdown (from pdf.preview_url or pdf file),
    // prepare prompt template, call LLM, save result
    public String generateReport(Integer chatId) throws Exception {
        Optional<ChatSession> opt = chatSessionRepository.findById(chatId);
        if (opt.isEmpty()) throw new RuntimeException("chat session not found");
        ChatSession cs = opt.get();
        // find pdf markdown content
        String md = pdfService.loadMarkdownForPdf(cs.getPdfId());
        // build prompt (internal template — you can modify)
        String prompt = defaultGenerationPrompt(cs, md);
        String reportMd = llmService.generateReport(prompt); // returns markdown
        Path p = reportPathForChat(chatId);
        Files.writeString(p, reportMd, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        // update chat_session state
        cs.setState("已生成");
        chatSessionRepository.save(cs);
        return reportMd;
    }

    public String getReportContent(Integer chatId) throws Exception {
        Path p = reportPathForChat(chatId);
        if (!Files.exists(p)) return null;
        return Files.readString(p);
    }

    public String editReport(Integer chatId, String userPrompt) throws Exception {
        // read existing report
        String current = getReportContent(chatId);
        if (current == null) current = "";
        String prompt = defaultEditPrompt(userPrompt, current);
        String newReport = llmService.generateReport(prompt);
        Path p = reportPathForChat(chatId);
        Files.writeString(p, newReport, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        return newReport;
    }

    private String defaultGenerationPrompt(ChatSession cs, String md) {
        // you can customize template here. The LLM will be instructed to produce a polished "report"
        return "You are an academic assistant. Generate a concise, structured reading report (in markdown) for the following paper. " +
                "Include: title, 3-sentence summary, key contributions, strengths & weaknesses, potential applications, using Simplified Chinese. " +
                "\n\nPaper title: " + cs.getTitle() + "\n\nPaper markdown:\n" + md;
    }

    private String defaultEditPrompt(String userPrompt, String existingReport) {
        return "You are an assistant that edits a report. The user says: \"" + userPrompt + "\". Edit the following report accordingly and output full markdown:\n\nExisting report:\n" + existingReport;
    }
}
