package com.theninth.pdf_reader_mineru.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.time.Instant;

@Service
public class FileStorageService {
    private final Path rootLocation;

    public FileStorageService(@Value("${app.file.upload-dir:./uploads}") String uploadDir) {
        this.rootLocation = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.rootLocation);
        } catch (IOException e) {
            throw new RuntimeException("无法创建上传目录", e);
        }
    }

    public String store(MultipartFile file, Integer uid) {
        String filename = StringUtils.cleanPath(file.getOriginalFilename());
        String folder = "user_" + (uid == null ? "anon" : uid);
        Path userDir = this.rootLocation.resolve(folder);
        try {
            Files.createDirectories(userDir);
            String savedName = Instant.now().toEpochMilli() + "_" + filename;
            Path target = userDir.resolve(savedName);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            // 返回相对路径（可由前端拼接或映射静态资源）
            return "/uploads/" + folder + "/" + savedName;
        } catch (IOException e) {
            throw new RuntimeException("存储文件失败", e);
        }
    }
}
