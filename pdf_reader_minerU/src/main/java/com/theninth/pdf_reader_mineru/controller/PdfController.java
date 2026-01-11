package com.theninth.pdf_reader_mineru.controller;

import com.theninth.pdf_reader_mineru.entity.Pdf;
import com.theninth.pdf_reader_mineru.repository.PdfRepository;
import com.theninth.pdf_reader_mineru.security.JwtUtil;
import com.theninth.pdf_reader_mineru.service.PdfService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/pdf")
public class PdfController {

    private final PdfService pdfService;
    private final JwtUtil jwtUtil;
    private final PdfRepository pdfRepository;


    public PdfController(PdfService pdfService, JwtUtil jwtUtil, PdfRepository pdfRepository) {
        this.pdfService = pdfService;
        this.jwtUtil = jwtUtil;
        this.pdfRepository = pdfRepository;
    }

    /**
     * Upload endpoint
     * Header: Authorization: Bearer <token>
     * Form fields: file (multipart), parentFolderName (optional)
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> uploadMultiple(@RequestParam("files") MultipartFile[] files,
                                            @RequestParam(value = "parentFolderName", required = false) String parentFolderName,
                                            @RequestParam(value = "uid", required = false) Integer uid) {
        if (files == null || files.length == 0) {
            return ResponseEntity.badRequest().body(Map.of("error", "no files"));
        }
        if (uid == null) uid = 1;
        List<Pdf> saved = new ArrayList<>();
        for (MultipartFile f : files) {
            try {
                Pdf pdf = pdfService.storeAndSave(f, parentFolderName, uid); // uid=1 for local dev
                saved.add(pdf);
            } catch (Exception ex) {
                ex.printStackTrace();
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body(Map.of("error", "failed to save " + f.getOriginalFilename(), "detail", ex.getMessage()));
            }
        }
        // 返回保存的数组（前端直接使用 res.data）
        return ResponseEntity.ok(saved);
    }

    /**
     * List PDFs for current user.
     * If Authorization header absent/invalid returns 401.
     */
    @GetMapping("/list")
    public ResponseEntity<?> listMyPdfs(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        try {
            Integer uid = extractUidFromAuthHeader(authorization);
            if (uid == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
            List<Pdf> list = pdfService.listByUid(uid);
            return ResponseEntity.ok(list);
        } catch (io.jsonwebtoken.JwtException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Invalid token"));
        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error", ex.getMessage()));
        }
    }

    /**
     * Get pdf details by id (no auth required for now — up to you)
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getPdf(@PathVariable("id") Integer id) {
        Optional<Pdf> opt = pdfService.findById(id);
        if (opt.isPresent()) {
            return ResponseEntity.ok(opt.get()); // ResponseEntity<Pdf>
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "not found")); // ResponseEntity<Map<String,String>>
        }
    }

    // PdfController.java (add this method)
    @GetMapping("/list/public")
    public ResponseEntity<?> listPublic() {
        try {
            List<Pdf> list = pdfRepository.findAll(); // 或 pdfRepository.findAll()
            return ResponseEntity.ok(list);
        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error", ex.getMessage()));
        }
    }




    // ---- helper ----
    private Integer extractUidFromAuthHeader(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) return null;
        String token = authorization.substring(7);
        Jws<Claims> jws = jwtUtil.parseToken(token);
        Object uidObj = jws.getBody().get("uid");
        if (uidObj == null) return null;
        if (uidObj instanceof Integer) return (Integer) uidObj;
        if (uidObj instanceof Long) return ((Long) uidObj).intValue();
        if (uidObj instanceof Number) return ((Number) uidObj).intValue();
        // sometimes claims stored as String
        try {
            return Integer.parseInt(uidObj.toString());
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 触发对指定 pdf 的 markdown 生成（同步）。返回更新后的 Pdf 实体。
     * Header: Authorization: Bearer <token>
     */
    @PostMapping("/{id}/generate-markdown")
    public ResponseEntity<?> generateMarkdown(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
                                              @PathVariable("id") Integer id) {
        try {
            Integer uid = extractUidFromAuthHeader(authorization);
            if (uid == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
            }
            Pdf updated = pdfService.generateMarkdown(id, uid);
            return ResponseEntity.ok(updated);
        } catch (io.jsonwebtoken.JwtException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Invalid token"));
        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error", ex.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deletePdf(@PathVariable("id") Integer id) {
        try {
            pdfService.deletePdf(id);
            return ResponseEntity.ok(Map.of("ok", true));
        } catch (RuntimeException ex) {
            // 业务相关错误（例如未找到）
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", ex.getMessage()));
        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error", ex.getMessage()));
        }
    }

}
