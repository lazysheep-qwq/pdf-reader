package com.theninth.pdf_reader_mineru.controller;

import com.theninth.pdf_reader_mineru.entity.Pdf;
import com.theninth.pdf_reader_mineru.entity.ChatSession;
import com.theninth.pdf_reader_mineru.repository.PdfRepository;
import com.theninth.pdf_reader_mineru.repository.ChatSessionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.time.format.DateTimeFormatter;
import java.time.ZoneId;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final PdfRepository pdfRepository;
    private final ChatSessionRepository chatSessionRepository;

    public TaskController(PdfRepository pdfRepository, ChatSessionRepository chatSessionRepository) {
        this.pdfRepository = pdfRepository;
        this.chatSessionRepository = chatSessionRepository;
    }


    // Return list of tasks: each PDF plus latest chat_session if any
    @GetMapping("/list")
    public ResponseEntity<?> listTasks(@RequestParam(value = "uid")Integer uid) {

        List<Pdf> pdfs = pdfRepository.findByUid(uid);
        List<Map<String, Object>> out = new ArrayList<>();
        for (Pdf p : pdfs) {
            Map<String, Object> m = new HashMap<>();
            m.put("pdfId", p.getId());
            m.put("name", p.getName());
            m.put("uploadTime", p.getUploadTime()); // timestamp
            m.put("status", p.getStatus());
            // find latest chat_session for this pdf
            Optional<ChatSession> latest = chatSessionRepository.findTopByPdfIdOrderByUpdatedDesc(p.getId());
            if (latest.isPresent()) {
                ChatSession cs = latest.get();
                m.put("chatId", cs.getChatId());
                m.put("taskState", cs.getState());
                m.put("taskTitle", cs.getTitle());
                m.put("taskUpdated", cs.getUpdated());
            } else {
                m.put("chatId", null);
                m.put("taskState", null);
            }
            out.add(m);
        }
        return ResponseEntity.ok(out);
    }


}
