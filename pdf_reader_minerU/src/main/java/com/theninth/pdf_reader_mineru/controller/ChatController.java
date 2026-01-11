package com.theninth.pdf_reader_mineru.controller;

import com.theninth.pdf_reader_mineru.entity.ChatMessage;
import com.theninth.pdf_reader_mineru.entity.ChatSession;
import com.theninth.pdf_reader_mineru.security.JwtUtil;
import com.theninth.pdf_reader_mineru.service.ChatService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;
    private final JwtUtil jwtUtil;

    public ChatController(ChatService chatService, JwtUtil jwtUtil) {
        this.chatService = chatService;
        this.jwtUtil = jwtUtil;
    }

    // helper to extract uid from Authorization header (same logic as PdfController)
    private Integer extractUidFromAuthHeader(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) return null;
        String token = authorization.substring(7);
        var jws = jwtUtil.parseToken(token);
        Object uidObj = jws.getBody().get("uid");
        if (uidObj == null) return null;
        if (uidObj instanceof Integer) return (Integer) uidObj;
        if (uidObj instanceof Long) return ((Long) uidObj).intValue();
        if (uidObj instanceof Number) return ((Number) uidObj).intValue();
        try { return Integer.parseInt(uidObj.toString()); } catch (Exception e) { return null; }
    }

    /**
     * 创建会话
     * Body: {"pdfId": 1, "title": "论文分析"}
     * Header: Authorization: Bearer <token>
     */
    @PostMapping("/session")
    public ResponseEntity<?> createSession(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
                                           @RequestBody Map<String, Object> body) {
        try {
            Integer uid = extractUidFromAuthHeader(authorization);
            if (uid == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));

            Integer pdfId = body.get("pdfId") == null ? null : (Integer) ( (Number) body.get("pdfId") ).intValue();
            String title = body.get("title") == null ? null : body.get("title").toString();
            ChatSession s = chatService.createSession(uid, pdfId, title);
            return ResponseEntity.ok(s);
        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.status(500).body(Map.of("error", ex.getMessage()));
        }
    }

    /**
     * 获取会话消息
     */
    @GetMapping("/{chatId}/messages")
    public ResponseEntity<?> getMessages(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
                                         @PathVariable("chatId") Integer chatId) {
        try {
            Integer uid = extractUidFromAuthHeader(authorization);
            if (uid == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
            List<ChatMessage> list = chatService.listMessages(chatId);
            return ResponseEntity.ok(list);
        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.status(500).body(Map.of("error", ex.getMessage()));
        }
    }

    /**
     * 向会话发送一条用户消息并得到模型回复（同步）
     * Body: {"message": "请帮我分析这篇论文的主要贡献"}
     */
    @PostMapping("/{chatId}/message")
    public ResponseEntity<?> sendMessage(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
                                         @PathVariable("chatId") Integer chatId,
                                         @RequestBody Map<String, Object> body) {
        try {
            Integer uid = extractUidFromAuthHeader(authorization);
            if (uid == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
            String message = body.get("message") == null ? "" : body.get("message").toString();
            if (message.isBlank()) return ResponseEntity.badRequest().body(Map.of("error", "message required"));

            String reply = chatService.userSendAndGetReply(chatId, uid, message);
            return ResponseEntity.ok(Map.of("reply", reply));
        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.status(500).body(Map.of("error", ex.getMessage()));
        }
    }
}
