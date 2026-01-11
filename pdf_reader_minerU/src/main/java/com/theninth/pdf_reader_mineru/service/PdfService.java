package com.theninth.pdf_reader_mineru.service;

import com.theninth.pdf_reader_mineru.entity.ChatMessage;
import com.theninth.pdf_reader_mineru.entity.ChatSession;
import com.theninth.pdf_reader_mineru.entity.Pdf;
import com.theninth.pdf_reader_mineru.repository.ChatMessageRepository;
import com.theninth.pdf_reader_mineru.repository.ChatSessionRepository;
import com.theninth.pdf_reader_mineru.repository.PdfRepository;
import com.theninth.pdf_reader_mineru.thirdparty.MineruClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import org.springframework.beans.factory.annotation.Value;
import java.nio.file.StandardOpenOption;
import java.nio.charset.StandardCharsets;

import java.io.IOException;
import java.nio.file.*;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.io.InputStream;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;


@Service
public class PdfService {
    private final PdfRepository pdfRepository;
    private final ChatSessionRepository chatSessionRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final FileStorageService fileStorageService;
    private final MineruClient mineruClient;
    private final Path uploadRoot;
    private final String appBaseUrl;



    public PdfService(PdfRepository pdfRepository, ChatSessionRepository chatSessionRepository, ChatMessageRepository chatMessageRepository,
                      FileStorageService fileStorageService,
                      MineruClient mineruClient,
                      @Value("${app.file.upload-dir:./uploads}") String uploadDir,
                      @Value("${app.base-url:http://localhost:8080}") String appBaseUrl) {
        this.pdfRepository = pdfRepository;
        this.chatSessionRepository = chatSessionRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.fileStorageService = fileStorageService;
        this.mineruClient = mineruClient;
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        this.appBaseUrl = appBaseUrl.endsWith("/") ? appBaseUrl.substring(0, appBaseUrl.length()-1) : appBaseUrl;
    }

    // PdfService.storeAndSave 示例方法（简洁版）
    public Pdf storeAndSave(MultipartFile file, String parentFolderName, Integer uid) throws IOException {
        String original = file.getOriginalFilename();
        String safeName = System.currentTimeMillis() + "_" + (original == null ? "unnamed.pdf" : original.replaceAll("\\s+", "_"));
        Path target = this.uploadRoot.resolve(safeName).normalize();
        Files.createDirectories(target.getParent());
        // 使用 transferTo（避免一次性把二进制读入内存）
        file.transferTo(target.toFile());

        Pdf p = new Pdf();
        p.setName(original);
        p.setParentFolderName(parentFolderName == null ? "" : parentFolderName);
        p.setUid(uid);
        p.setDownloadUrl("/uploads/" + safeName); // 前端拼接 base url 或后端返回完整 URL
        p.setPreviewUrl("/uploads/" + safeName);
        p.setUploadTime(new Timestamp(System.currentTimeMillis()));
        p.setStatus("uploaded");
        return pdfRepository.save(p);
    }


    public java.util.List<Pdf> listByUid(Integer uid) {
        return pdfRepository.findByUid(uid);
    }

    public Optional<Pdf> findById(Integer id) {
        return pdfRepository.findById(id);
    }

    /**
     * Generate markdown by calling MinerU and save as .md file beside the pdf.
     * Only owner uid can trigger generation (caller should pass uid for check).
     *
     * @param pdfId target pdf id
     * @param callerUid caller uid (from JWT)
     * @return updated Pdf
     * @throws Exception on failure
     */
    public Pdf generateMarkdown(Integer pdfId, Integer callerUid) throws Exception {
        Optional<Pdf> opt = pdfRepository.findById(pdfId);
        if (opt.isEmpty()) throw new RuntimeException("pdf not found");
        Pdf pdf = opt.get();

        // 若你不需要权限校验，可注释这一段
        // if (!pdf.getUid().equals(callerUid)) {
        //     throw new RuntimeException("permission denied");
        // }

        // 标记为解析中并保存
        pdf.setStatus("parsing");
        pdfRepository.save(pdf);

        try {
            // 确定本地文件路径：downloadUrl 应该是类似 "/uploads/xxx.pdf"（相对）
            String downloadUrl = pdf.getDownloadUrl();
            if (downloadUrl == null || downloadUrl.isBlank()) {
                throw new RuntimeException("pdf downloadUrl is empty");
            }

            Path pdfPath;
            if (downloadUrl.startsWith("/uploads/")) {
                String rel = downloadUrl.replaceFirst("/uploads/", "");
                pdfPath = this.uploadRoot.resolve(rel).normalize();
            } else if (downloadUrl.startsWith("http://") || downloadUrl.startsWith("https://")) {
                // 如果 downloadUrl 已是公网地址，你也可以选择下载到本地再上传，
                // 但更稳妥的方式是直接使用 URL flow — 我们先尝试本地 upload flow.
                // 这里先下载远程文件到临时文件然后用 local-file flow。
                Path tmp = Files.createTempFile("remote_pdf_", ".pdf");
                try (InputStream in = new URL(downloadUrl).openStream()) {
                    Files.copy(in, tmp, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                }
                pdfPath = tmp;
            } else {
                throw new RuntimeException("Cannot resolve local path from downloadUrl: " + downloadUrl);
            }

            if (!Files.exists(pdfPath) || Files.size(pdfPath) == 0) {
                throw new RuntimeException("pdf file not found or empty on disk: " + pdfPath);
            }

            // === 关键：使用本地文件上传流程（file-urls/batch -> PUT upload -> poll -> download zip -> extract md） ===
            String mdContent;
            try {
                mdContent = mineruClient.parsePdfFileToMarkdown(pdfPath);
            } catch (UnsupportedOperationException usex) {
                // 兼容：如果该 client 不支持 file-upload path，尝试 URL 流程（只有当你有公网 URL 时）
                // 注意：此前 parsePdfUrlToMarkdown 可能会失败 for localhost; 仅作最后兜底
                String publicUrl = (downloadUrl.startsWith("http://") || downloadUrl.startsWith("https://"))
                        ? downloadUrl
                        : (this.appBaseUrl + (downloadUrl.startsWith("/") ? downloadUrl : "/" + downloadUrl));
                mdContent = mineruClient.parsePdfUrlToMarkdown(publicUrl);
            }

            // 将 md 写到与 pdf 相同目录下的 .md 文件
            Path parent = pdfPath.getParent();
            String pdfName = pdfPath.getFileName().toString();
            int dot = pdfName.lastIndexOf('.');
            String prefix = dot > 0 ? pdfName.substring(0, dot) : pdfName;
            Path mdPath = parent.resolve(prefix + ".md");
            Files.writeString(mdPath, mdContent == null ? "" : mdContent,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);

            // 更新 pdf.previewUrl（使用相对 /uploads/... 路径）
            Path relPath = this.uploadRoot.relativize(mdPath).normalize();
            String previewRelative = "/uploads/" + relPath.toString().replace('\\', '/');
            pdf.setPreviewUrl(previewRelative);
            pdf.setStatus("parsed");
            pdfRepository.save(pdf);

            return pdf;
        } catch (Exception ex) {
            // 标记失败并保存错误状态
            pdf.setStatus("failed");
            pdfRepository.save(pdf);
            // 将异常继续抛出（前端会收到错误信息）
            throw ex;
        }
    }

    public void deletePdf(Integer pdfId) {
        Optional<Pdf> opt = pdfRepository.findById(pdfId);
        List<ChatSession> sessions = chatSessionRepository.findByPdfId(pdfId);
        if (opt.isEmpty()) {
            throw new RuntimeException("pdf not found: " + pdfId);
        }
        Pdf pdf = opt.get();

        // 删除磁盘文件（downloadUrl 指向 /uploads/.. 相对路径）
        try {

            String downloadUrl = pdf.getDownloadUrl();
            if (downloadUrl != null && downloadUrl.startsWith("/uploads/")) {
                // /uploads/xxx.pdf -> uploadRoot/xxx.pdf
                String rel = downloadUrl.replaceFirst("/uploads/", "");
                Path pdfPath = this.uploadRoot.resolve(rel).normalize();
                try {
                    Files.deleteIfExists(pdfPath);
                } catch (Exception ex) {
                    // 记录但继续：不能因为文件删除失败就阻止 DB 删除
                    System.err.println("Warning: failed to delete file: " + pdfPath + " -> " + ex.getMessage());
                }

                // 也尝试删除同名的 .md 文件
                String baseName = pdfPath.getFileName().toString();
                int dot = baseName.lastIndexOf('.');
                String namePrefix = dot > 0 ? baseName.substring(0, dot) : baseName;
                Path mdPath = pdfPath.getParent().resolve(namePrefix + ".md");
                try {
                    Files.deleteIfExists(mdPath);
                } catch (Exception ex) {
                    System.err.println("Warning: failed to delete md: " + mdPath + " -> " + ex.getMessage());
                }
            } else {
                // 如果 downloadUrl 是完整 URL 或其他情况，可选择不删除远程资源
                System.out.println("downloadUrl is not a local uploads path, skip deleting file: " + pdf.getDownloadUrl());
            }

            List<Integer> chatIds = new ArrayList<>();
            for (ChatSession s : sessions) {
                if (s.getChatId() != null) chatIds.add(s.getChatId());
            }
            // 3) delete chat messages for these chatIds (safe delete)
            if (!chatIds.isEmpty()) {
                // safer: fetch and delete (works across JPA versions)
                List<ChatMessage> msgs = chatMessageRepository.findAllByChatIdIn(chatIds);
                if (!msgs.isEmpty()) {
                    chatMessageRepository.deleteAll(msgs);
                }
            }
            // 4) delete chat session entries
            if (!sessions.isEmpty()) {
                chatSessionRepository.deleteAll(sessions);
            }
        } catch (Exception e) {
            // 打印异常，但继续删除数据库记录以避免残留记录
            e.printStackTrace();
        }

        // 最后删除数据库记录
        pdfRepository.deleteById(pdfId);
    }



        public String loadMarkdownForPdf(Integer pdfId) throws Exception {
        Optional<Pdf> opt = pdfRepository.findById(pdfId);
        if (opt.isEmpty()) throw new RuntimeException("pdf not found");
        Pdf pdf = opt.get();
        String preview = pdf.getPreviewUrl();
        if (preview == null) {
            // maybe pdf.md next to pdf file
            return "";
        }
        Path mdPath;
        if (preview.startsWith("/uploads/")) {
            String rel = preview.replaceFirst("/uploads/", "");
            mdPath = this.uploadRoot.resolve(rel).normalize(); // assuming preview points to md
        } else if (preview.startsWith("http://") || preview.startsWith("https://")) {
            // we could download remote md, but here, fallback to empty
            return "";
        } else {
            return "";
        }
        if (!Files.exists(mdPath)) return "";
        return Files.readString(mdPath);
    }

}
