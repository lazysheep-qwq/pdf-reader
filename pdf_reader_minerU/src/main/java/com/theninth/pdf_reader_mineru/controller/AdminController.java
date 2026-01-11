package com.theninth.pdf_reader_mineru.controller;

import com.theninth.pdf_reader_mineru.entity.User;
import com.theninth.pdf_reader_mineru.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import com.theninth.pdf_reader_mineru.entity.Pdf;
import com.theninth.pdf_reader_mineru.entity.ChatSession;
import com.theninth.pdf_reader_mineru.repository.PdfRepository;
import com.theninth.pdf_reader_mineru.repository.ChatSessionRepository;
import com.theninth.pdf_reader_mineru.service.PdfService;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final UserRepository userRepository;
    private final PdfRepository pdfRepository;
    private final ChatSessionRepository chatSessionRepository;
    private final PdfService pdfService;
    private final String adminPassword;

    public AdminController(UserRepository userRepository,
                           PdfRepository pdfRepository,
                           ChatSessionRepository chatSessionRepository,
                           PdfService pdfService,
                           @Value("${app.admin.password:change_me_locally}") String adminPassword) {
        this.userRepository = userRepository;
        this.pdfRepository = pdfRepository;
        this.chatSessionRepository = chatSessionRepository;
        this.pdfService = pdfService;
        this.adminPassword = adminPassword;
    }

    // --- 新：列出所有用户及其任务（PDF 列表 + 最新 chat info）
    @GetMapping("/users-with-tasks")
    public ResponseEntity<?> listUsersWithTasks(@RequestHeader(value = "X-Admin-Password", required = false) String headerPw) {
        if (headerPw == null || !headerPw.equals(adminPassword)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "admin auth required"));
        }
        List<User> users = userRepository.findAll();
        List<Map<String, Object>> out = new ArrayList<>();
        for (User u : users) {
            Map<String, Object> ui = new HashMap<>();
            ui.put("uid", u.getUid());
            ui.put("username", u.getUsername());

            // fetch user's PDFs
            List<Pdf> pdfs = pdfRepository.findByUid(u.getUid());
            List<Map<String, Object>> pdfInfos = new ArrayList<>();
            for (Pdf p : pdfs) {
                Map<String, Object> pm = new HashMap<>();
                pm.put("pdfId", p.getId());
                pm.put("name", p.getName());
                pm.put("uploadTime", p.getUploadTime());
                pm.put("status", p.getStatus());
                // latest chat session for this pdf (if any)
                Optional<ChatSession> latest = chatSessionRepository.findTopByPdfIdOrderByUpdatedDesc(p.getId());
                latest.ifPresent(cs -> {
                    pm.put("chatId", cs.getChatId());
                    pm.put("taskState", cs.getState());
                    pm.put("taskTitle", cs.getTitle());
                    pm.put("taskUpdated", cs.getUpdated());
                });
                pdfInfos.add(pm);
            }
            ui.put("pdfCount", pdfs.size());
            ui.put("pdfs", pdfInfos);
            out.add(ui);
        }
        return ResponseEntity.ok(out);
    }

    // --- 新：删除指定用户的所有任务（物理文件 + DB 数据）
    @DeleteMapping("/users/{uid}/tasks")
    public ResponseEntity<?> deleteUserTasks(@PathVariable Integer uid,
                                             @RequestHeader(value = "X-Admin-Password", required = false) String headerPw) {
        if (headerPw == null || !headerPw.equals(adminPassword)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "admin auth required"));
        }

        // fetch pdfs for user
        List<Pdf> pdfs = pdfRepository.findByUid(uid);
        for (Pdf p : pdfs) {
            try {
                pdfService.deletePdf(p.getId()); // use your cascade delete
            } catch (Exception ex) {
                ex.printStackTrace();
                // 如果删除某一篇失败，继续尝试删除其他的；将错误记录在结果里
            }
        }
        return ResponseEntity.ok(Map.of("ok", true, "deletedCount", pdfs.size()));
    }

    // 简单密码校验：前端将密码传到此接口，返回 ok:true/false
    @PostMapping("/auth")
    public ResponseEntity<?> auth(@RequestBody Map<String, String> body) {
        String pw = body.get("password");
        if (pw != null && pw.equals(adminPassword)) {
            return ResponseEntity.ok(Map.of("ok", true));
        } else {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("ok", false, "error", "invalid password"));
        }
    }

    // 返回所有用户（仅在 admin 已验证后的页面里调用；接口本身做再次密码校验）
    @GetMapping("/users")
    public ResponseEntity<?> listUsers(@RequestHeader(value = "X-Admin-Password", required = false) String headerPw) {
        if (headerPw == null || !headerPw.equals(adminPassword)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "admin auth required"));
        }
        List<User> users = userRepository.findAll();
        return ResponseEntity.ok(users);
    }

    // 删除用户（同时可考虑删除与该用户相关的数据）
    @DeleteMapping("/users/{uid}")
    public ResponseEntity<?> deleteUser(@PathVariable Integer uid,
                                        @RequestHeader(value = "X-Admin-Password", required = false) String headerPw) {
        if (headerPw == null || !headerPw.equals(adminPassword)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "admin auth required"));
        }
        Optional<User> opt = userRepository.findById(uid);
        if (opt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "user not found"));
        }
        userRepository.deleteById(uid);
        return ResponseEntity.ok(Map.of("ok", true));
    }
}


