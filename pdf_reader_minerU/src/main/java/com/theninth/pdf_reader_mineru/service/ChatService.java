package com.theninth.pdf_reader_mineru.service;

import com.theninth.pdf_reader_mineru.entity.ChatMessage;
import com.theninth.pdf_reader_mineru.entity.ChatSession;
import com.theninth.pdf_reader_mineru.entity.Pdf;
import com.theninth.pdf_reader_mineru.repository.ChatMessageRepository;
import com.theninth.pdf_reader_mineru.repository.ChatSessionRepository;
import com.theninth.pdf_reader_mineru.repository.PdfRepository;
import com.theninth.pdf_reader_mineru.thirdparty.QwenClient;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

@Service
public class ChatService {

    private final ChatSessionRepository sessionRepo;
    private final ChatMessageRepository messageRepo;
    private final PdfRepository pdfRepo;
    private final QwenClient qwenClient;
    private final Path uploadRoot;

    // 截断长度：防止发送太长的 Markdown 导致请求失败或超 context，单位字符
    private static final int MARKDOWN_MAX_CHARS = 20000;
    private static final int MARKDOWN_TRUNCATE_TO = 15000;

    public ChatService(ChatSessionRepository sessionRepo,
                       ChatMessageRepository messageRepo,
                       PdfRepository pdfRepo,
                       QwenClient qwenClient,
                       @org.springframework.beans.factory.annotation.Value("${app.file.upload-dir:./uploads}") String uploadDir) {
        this.sessionRepo = sessionRepo;
        this.messageRepo = messageRepo;
        this.pdfRepo = pdfRepo;
        this.qwenClient = qwenClient;
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public ChatSession createSession(Integer uid, Integer pdfId, String title) {
        ChatSession s = new ChatSession();
        s.setUid(uid);
        s.setPdfId(pdfId);
        s.setTitle(title == null ? "分析会话" : title);
        s.setState("进行中");
        s.setUpdated(new Timestamp(System.currentTimeMillis()));
        return sessionRepo.save(s);
    }

    public List<ChatMessage> listMessages(Integer chatId) {
        return messageRepo.findByChatIdOrderByTimestampAsc(chatId);
    }

    public ChatMessage saveMessage(Integer chatId, String sender, String message) {
        ChatMessage m = new ChatMessage();
        m.setChatId(chatId);
        m.setSender(sender);
        m.setMessage(message);
        m.setTimestamp(new Timestamp(System.currentTimeMillis()));
        return messageRepo.save(m);
    }


    /**
     * 发送用户消息并调用 Qwen 得到回复（同步流程）：
     * 1) 读取 pdf 的 markdown（如果可读）把它作为上下文
     * 2) 根据长度策略决定是否截断
     * 3) 调用 qwenClient.chatWithMarkdown(...) 获取回复
     * 4) 保存用户消息与模型回复并返回模型回复文本
     */
    public String userSendAndGetReply(Integer chatId, Integer uid, String userMessage) throws Exception {
        Optional<ChatSession> opt = sessionRepo.findById(chatId);
        if (opt.isEmpty()) throw new RuntimeException("chat session not found");
        ChatSession session = opt.get();
        // 校验用户是否为会话创建者（可选）：目前不强制校验，若需校验可比较 session.getUid() 与 uid
        // 读取 pdf markdown（如果有）
        String markdown = "";
        if (session.getPdfId() != null) {
            Optional<Pdf> pdfOpt = pdfRepo.findById(session.getPdfId());
            if (pdfOpt.isPresent()) {
                Pdf pdf = pdfOpt.get();
                String previewUrl = pdf.getPreviewUrl();
                if (previewUrl != null) {
                    // 如果是本地 /uploads/...，尝试读取磁盘文件
                    if (previewUrl.startsWith("/uploads/")) {
                        String rel = previewUrl.replaceFirst("/uploads/", "");
                        Path mdPath = uploadRoot.resolve(rel).normalize();
                        if (Files.exists(mdPath)) {
                            markdown = Files.readString(mdPath);
                        }
                    } else if (previewUrl.startsWith("http://") || previewUrl.startsWith("https://")) {
                        // 远程 URL: 若可访问，可直接作为上下文（或先远程 fetch 本地保存）
                        // 这里简单把 URL 放入上下文提醒模型去参考（推荐在生产中先fetch内容）
                        markdown = "Remote document: " + previewUrl;
                    }
                }
            }
        }

        // 截断策略
        if (markdown.length() > MARKDOWN_MAX_CHARS) {
            markdown = markdown.substring(0, MARKDOWN_TRUNCATE_TO) + "\n\n[...truncated: original content too long]";
        }

        // 保存用户消息
        saveMessage(chatId, "user", userMessage);

        // 调用模型
        String reply = String.valueOf(qwenClient.chatWithMarkdown(markdown, userMessage));

        // 保存模型回复
        saveMessage(chatId, "assistant", reply);

        // 更新会话更新时间
        session.setUpdated(new Timestamp(System.currentTimeMillis()));
        sessionRepo.save(session);

        return reply;
    }
}
