package com.theninth.pdf_reader_mineru.thirdparty;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * MinerU client supporting:
 *  - submitting public URL -> parse (parsePdfUrlToMarkdown)
 *  - submitting local file(s) via /file-urls/batch -> PUT upload -> poll extract results -> download zip -> extract markdown
 *
 * Replace AUTH token in application.yml: thirdparty.mineru.token
 */
@Service
public class MineruClient {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${thirdparty.mineru.batch-url:https://mineru.net/api/v4/file-urls/batch}")
    private String batchTaskUrl;

    @Value("${thirdparty.mineru.extract-results-url:https://mineru.net/api/v4/extract-results/batch/%s}")
    private String extractResultsUrlTemplate;

    @Value("${thirdparty.mineru.extract-task-url:https://mineru.net/api/v4/extract/task}")
    private String extractTaskUrl;

    @Value("${thirdparty.mineru.token:}")
    private String token;

    // poll config
    private final int maxPollAttempts = 60;
    private final int pollDelayMs = 3000;

    public MineruClient() {
        this.restTemplate = new RestTemplate();
    }

    /**
     * If you already have a public file URL, call this.
     * MinerU may accept a URL-based flow on some endpoints; keep as fallback.
     */
    public String parsePdfUrlToMarkdown(String fileUrl) throws Exception {
        // reuse earlier simple submitTaskByUrl -> wait -> download
        // Here we attempt to call extract/task with JSON {url: fileUrl}. If mineru uses file-urls/batch,
        // prefer parsePdfFileToMarkdown which uses file-urls/batch.
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (token != null && !token.isBlank()) headers.setBearerAuth(token);

        Map<String, Object> body = new HashMap<>();
        body.put("url", fileUrl);
        body.put("is_ocr", false);
        body.put("enable_formula", true);
        body.put("enable_table", true);
        body.put("language", "auto");

        HttpEntity<Map<String, Object>> req = new HttpEntity<>(body, headers);
        ResponseEntity<String> resp = restTemplate.postForEntity(extractTaskUrl, req, String.class);
        if (resp == null || !resp.getStatusCode().is2xxSuccessful()) {
            throw new RuntimeException("MinerU extract/task HTTP error: " + (resp == null ? "null" : resp.getStatusCode().value()) + " body:" + (resp == null ? "null" : resp.getBody()));
        }
        String respBody = resp.getBody();
        JsonNode root = objectMapper.readTree(respBody);
        // try read task id
        JsonNode data = root.has("data") ? root.get("data") : root;
        String taskId = null;
        if (data != null) {
            if (data.has("taskId")) taskId = data.get("taskId").asText();
            if (taskId == null && data.has("task_id")) taskId = data.get("task_id").asText(null);
        }
        if (taskId == null && root.has("taskId")) taskId = root.get("taskId").asText(null);
        if (taskId == null) throw new RuntimeException("Cannot find task id in MinerU response: " + respBody);

        // Poll via extract-results? The extract/task flow may have a different status endpoint.
        // For simplicity, reuse extract-results polling by wrapping taskId into a single-element batch-like poll:
        // But safer path is to use parsePdfFileToMarkdown (file-urls/batch) for local uploads.
        throw new UnsupportedOperationException("URL-based parse: unsupported in this client. Use parsePdfFileToMarkdown for local files or ensure MinerU supports /extract/task for URL.");
    }

    /**
     * High-level: upload local file via file-urls/batch -> upload -> poll -> download -> extract first md
     */
    public String parsePdfFileToMarkdown(Path pdfPath) throws Exception {
        if (!Files.exists(pdfPath)) throw new RuntimeException("file not found: " + pdfPath);

        // Build files meta for batch request
        Map<String, Object> fileMeta = new HashMap<>();
        fileMeta.put("name", pdfPath.getFileName().toString());
        fileMeta.put("is_ocr", false);
        try { fileMeta.put("size", Files.size(pdfPath)); } catch (Exception ignored) {}

        Map<String, Object> batchResponse = requestBatchUploadUrls(Collections.singletonList(fileMeta));
        String batchId = (String) batchResponse.get("batchId");
        @SuppressWarnings("unchecked")
        List<String> uploadUrls = (List<String>) batchResponse.get("uploadUrls");

        if (uploadUrls == null || uploadUrls.size() == 0) {
            throw new RuntimeException("MinerU returned no upload urls for batch");
        }

        // upload via PUT to the first url
        uploadFileViaPut(pdfPath, uploadUrls.get(0));

        // poll for extract results for this batch
        List<String> zipUrls = fetchExtractResultWithPolling(batchId);

        if (zipUrls.isEmpty()) {
            throw new RuntimeException("MinerU returned no zip urls");
        }
        // download first zip and extract markdown
        return downloadZipAndExtractMarkdown(zipUrls.get(0));
    }

    /**
     * Request upload urls via /file-urls/batch
     * Returns Map with keys: batchId (String), uploadUrls (List<String>)
     */
    /**
     * Request upload urls via /file-urls/batch using the official expected format:
     * {
     *   "files": [{"name":"demo.pdf","data_id":"abcd"}],
     *   "model_version": "vlm"
     * }
     *
     * Returns Map with keys: "batchId" -> String, "uploadUrls" -> List<String>
     */
    private Map<String, Object> requestBatchUploadUrls(List<Map<String, Object>> filesMeta) throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (token != null && !token.isBlank()) headers.setBearerAuth(token);

        List<String> debugResponses = new ArrayList<>();

        // --- Candidate A: official example (name + data_id) ---
        {
            List<Map<String,Object>> files = new ArrayList<>();
            for (Map<String,Object> m : filesMeta) {
                String fileName = (String) (m.get("name") != null ? m.get("name") : m.get("fileName"));
                String dataId = UUID.randomUUID().toString().replaceAll("-", "");
                Map<String,Object> f = new HashMap<>();
                f.put("name", fileName);
                f.put("data_id", dataId);
                files.add(f);
                m.put("data_id", dataId);
            }
            Map<String,Object> payload = new HashMap<>();
            payload.put("files", files);
            payload.put("model_version", "vlm");
            String json = objectMapper.writeValueAsString(payload);
            System.out.println("[MinerU] Try A payload: " + json);
            HttpEntity<String> req = new HttpEntity<>(json, headers);
            ResponseEntity<String> resp = restTemplate.postForEntity(batchTaskUrl, req, String.class);
            String body = resp == null ? null : resp.getBody();
            System.out.println("[MinerU] Try A resp status=" + (resp == null ? "null" : resp.getStatusCode()) + " body=" + body);
            debugResponses.add("A => " + body);
            if (resp != null && resp.getStatusCode().is2xxSuccessful() && body != null) {
                JsonNode root = objectMapper.readTree(body);
                if (root.has("code") && root.get("code").asInt() == 0) {
                    JsonNode data = root.get("data");
                    String batchId = data.has("batch_id") ? data.get("batch_id").asText() : null;
                    List<String> urls = new ArrayList<>();
                    if (data.has("file_urls") && data.get("file_urls").isArray()) {
                        for (JsonNode u : data.get("file_urls")) urls.add(u.asText());
                    }
                    if (batchId != null && !urls.isEmpty()) {
                        Map<String,Object> out = new HashMap<>();
                        out.put("batchId", batchId);
                        out.put("uploadUrls", urls);
                        return out;
                    }
                }
            }
        }

        // --- Candidate B: include size (some backends expect size) ---
        {
            List<Map<String,Object>> files = new ArrayList<>();
            for (Map<String,Object> m : filesMeta) {
                String fileName = (String) (m.get("name") != null ? m.get("name") : m.get("fileName"));
                String dataId = m.containsKey("data_id") ? (String)m.get("data_id") : UUID.randomUUID().toString().replaceAll("-","");
                long size = -1;
                try { size = Files.size(Paths.get((String)m.getOrDefault("filePath", fileName))); } catch (Exception ignored) {}
                Map<String,Object> f = new HashMap<>();
                f.put("name", fileName);
                f.put("data_id", dataId);
                if (size >= 0) f.put("size", size);
                files.add(f);
                m.put("data_id", dataId);
            }
            Map<String,Object> payload = new HashMap<>();
            payload.put("files", files);
            payload.put("model_version", "vlm");
            String json = objectMapper.writeValueAsString(payload);
            System.out.println("[MinerU] Try B payload: " + json);
            HttpEntity<String> req = new HttpEntity<>(json, headers);
            ResponseEntity<String> resp = restTemplate.postForEntity(batchTaskUrl, req, String.class);
            String body = resp == null ? null : resp.getBody();
            System.out.println("[MinerU] Try B resp status=" + (resp == null ? "null" : resp.getStatusCode()) + " body=" + body);
            debugResponses.add("B => " + body);
            if (resp != null && resp.getStatusCode().is2xxSuccessful() && body != null) {
                JsonNode root = objectMapper.readTree(body);
                if (root.has("code") && root.get("code").asInt() == 0) {
                    JsonNode data = root.get("data");
                    String batchId = data.has("batch_id") ? data.get("batch_id").asText() : null;
                    List<String> urls = new ArrayList<>();
                    if (data.has("file_urls") && data.get("file_urls").isArray()) {
                        for (JsonNode u : data.get("file_urls")) urls.add(u.asText());
                    }
                    if (batchId != null && !urls.isEmpty()) {
                        Map<String,Object> out = new HashMap<>();
                        out.put("batchId", batchId);
                        out.put("uploadUrls", urls);
                        return out;
                    }
                }
            }
        }

        // --- Candidate C: files as object map keyed by data_id ---
        {
            Map<String,Object> filesMap = new HashMap<>();
            for (Map<String,Object> m : filesMeta) {
                String fileName = (String) (m.get("name") != null ? m.get("name") : m.get("fileName"));
                String dataId = m.containsKey("data_id") ? (String)m.get("data_id") : UUID.randomUUID().toString().replaceAll("-","");
                Map<String,Object> v = new HashMap<>();
                v.put("name", fileName);
                filesMap.put(dataId, v);
                m.put("data_id", dataId);
            }
            Map<String,Object> payload = new HashMap<>();
            payload.put("files", filesMap);
            payload.put("model_version", "vlm");
            String json = objectMapper.writeValueAsString(payload);
            System.out.println("[MinerU] Try C payload: " + json);
            HttpEntity<String> req = new HttpEntity<>(json, headers);
            ResponseEntity<String> resp = restTemplate.postForEntity(batchTaskUrl, req, String.class);
            String body = resp == null ? null : resp.getBody();
            System.out.println("[MinerU] Try C resp status=" + (resp == null ? "null" : resp.getStatusCode()) + " body=" + body);
            debugResponses.add("C => " + body);
            if (resp != null && resp.getStatusCode().is2xxSuccessful() && body != null) {
                JsonNode root = objectMapper.readTree(body);
                if (root.has("code") && root.get("code").asInt() == 0) {
                    JsonNode data = root.get("data");
                    String batchId = data.has("batch_id") ? data.get("batch_id").asText() : null;
                    List<String> urls = new ArrayList<>();
                    if (data.has("file_urls") && data.get("file_urls").isArray()) {
                        for (JsonNode u : data.get("file_urls")) urls.add(u.asText());
                    }
                    if (batchId != null && !urls.isEmpty()) {
                        Map<String,Object> out = new HashMap<>();
                        out.put("batchId", batchId);
                        out.put("uploadUrls", urls);
                        return out;
                    }
                }
            }
        }

        // none matched — throw with debug info
        throw new RuntimeException("MinerU batch error: none of the candidate payload shapes accepted. Debug: " + String.join(" || ", debugResponses));
    }



    /**
     * Upload local file to given signed upload URL via HTTP PUT.
     * This method logs response body for diagnostics.
     */
    /**
     * Upload local file to given signed upload URL via HTTP PUT.
     * Tries multiple header/transfer-mode variants if necessary and logs full responses.
     */
    private void uploadFileViaPut(Path filePath, String uploadUrl) {
        // Read bytes once
        byte[] fileBytes;
        try {
            fileBytes = Files.readAllBytes(filePath);
        } catch (Exception e) {
            throw new RuntimeException("Failed read file: " + filePath + " -> " + e.getMessage(), e);
        }

        // Variants to try in order. Each variant defines whether to set Content-Type and the value, and whether to use chunked mode.
        class Variant { String contentType; boolean useChunked; Variant(String ct, boolean chunk){ this.contentType = ct; this.useChunked = chunk; } }
        List<Variant> variants = List.of(
                // A: no explicit Content-Type, use chunked streaming (closest to Python requests behavior)
                new Variant(null, true),
                // B: explicit Content-Type = application/pdf, chunked
                new Variant("application/pdf", true),
                // C: explicit Content-Type = application/octet-stream, chunked
                new Variant("application/octet-stream", true)
        );

        Exception lastEx = null;
        for (int i = 0; i < variants.size(); i++) {
            Variant v = variants.get(i);
            System.out.println("[MinerU] Upload attempt #" + (i+1) + " to: " + uploadUrl + " contentType=" + v.contentType + " chunked=" + v.useChunked);
            HttpURLConnection conn = null;
            try {
                URL url = new URL(uploadUrl); // do not modify or re-encode
                conn = (HttpURLConnection) url.openConnection();
                conn.setDoOutput(true);
                conn.setRequestMethod("PUT");
                conn.setConnectTimeout(30000);
                conn.setReadTimeout(30000);

                // Do NOT set Authorization header; signed URL contains signature
                // Optionally set content type if provided by variant
                if (v.contentType != null) {
                    conn.setRequestProperty("Content-Type", v.contentType);
                }

                if (v.useChunked) {
                    // let Java stream in chunked mode to avoid manually setting Content-Length
                    conn.setChunkedStreamingMode(0);
                } else {
                    // fallback: explicitly set Content-Length
                    conn.setRequestProperty("Content-Length", String.valueOf(fileBytes.length));
                }

                // write bytes
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(fileBytes);
                    os.flush();
                }

                int code = conn.getResponseCode();
                InputStream respStream = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
                String respBody = "";
                if (respStream != null) {
                    respBody = new String(respStream.readAllBytes());
                }
                System.out.println("[MinerU] Upload response code: " + code + " body: " + respBody);

                if (code / 100 == 2) {
                    // success
                    return;
                } else {
                    lastEx = new RuntimeException("Upload failed code=" + code + " body=" + respBody);
                    // try next variant
                }
            } catch (Exception ex) {
                lastEx = ex;
                System.err.println("[MinerU] upload attempt " + (i+1) + " error: " + ex.getMessage());
                // try next variant
            } finally {
                if (conn != null) conn.disconnect();
            }
        }

        // If we reach here, all variants failed
        throw new RuntimeException("uploadFileViaPut failed for all variants. last error: " + (lastEx == null ? "unknown" : lastEx.getMessage()), lastEx);
    }


    /**
     * Poll extract-results for given batchId until done or failed.
     * Return list of full_zip_url strings.
     */
    private List<String> fetchExtractResultWithPolling(String batchId) throws InterruptedException {
        String url = String.format(extractResultsUrlTemplate, batchId);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (token != null && !token.isBlank()) headers.setBearerAuth(token);

        HttpEntity<Void> req = new HttpEntity<>(headers);
        int attempts = 0;
        List<String> zipUrls = new ArrayList<>();

        while (attempts < maxPollAttempts) {
            attempts++;
            ResponseEntity<String> resp = restTemplate.exchange(url, HttpMethod.GET, req, String.class);
            String body = resp == null ? null : resp.getBody();
            System.out.println("Poll attempt " + attempts + " response: " + body);

            if (resp == null || !resp.getStatusCode().is2xxSuccessful()) {
                throw new RuntimeException("Poll HTTP error: " + (resp == null ? "null" : resp.getStatusCode().value()));
            }

            try {
                JsonNode root = objectMapper.readTree(body);
                if (root.has("code") && root.get("code").asInt() == 0 && "ok".equalsIgnoreCase(root.get("msg").asText())) {
                    JsonNode data = root.get("data");
                    if (data != null && data.has("extract_result") && data.get("extract_result").isArray()) {
                        boolean allDone = true;
                        for (JsonNode item : data.get("extract_result")) {
                            String state = item.has("state") ? item.get("state").asText() : null;
                            String fileName = item.has("fileName") ? item.get("fileName").asText() : (item.has("file_name") ? item.get("file_name").asText() : "unknown");
                            if ("done".equalsIgnoreCase(state)) {
                                if (item.has("fullZipUrl")) zipUrls.add(item.get("fullZipUrl").asText());
                                else if (item.has("full_zip_url")) zipUrls.add(item.get("full_zip_url").asText());
                            } else if ("failed".equalsIgnoreCase(state)) {
                                String err = item.has("errMsg") ? item.get("errMsg").asText() : (item.has("err_msg") ? item.get("err_msg").asText() : "unknown");
                                throw new RuntimeException("MinerU task failed for file " + fileName + ": " + err);
                            } else {
                                allDone = false;
                            }
                        }
                        if (!zipUrls.isEmpty()) return zipUrls;
                        if (!allDone) {
                            Thread.sleep(pollDelayMs);
                            continue;
                        } else {
                            // no zipUrls found but all done? maybe no output
                            throw new RuntimeException("All tasks done but no zip URLs returned: " + body);
                        }
                    } else {
                        // unexpected shape, wait and continue
                        Thread.sleep(pollDelayMs);
                        continue;
                    }
                } else {
                    throw new RuntimeException("MinerU poll returned error: " + body);
                }
            } catch (InterruptedException ie) {
                throw ie;
            } catch (Exception e) {
                throw new RuntimeException("Failed to parse MinerU poll response: " + e.getMessage() + " body:" + body, e);
            }
        }

        throw new RuntimeException("Timeout waiting for extract results (attempts=" + attempts + ")");
    }

    /**
     * Download zip and extract first md/txt/json -> return markdown/text content
     */
    private String downloadZipAndExtractMarkdown(String zipUrl) {
        try {
            ResponseEntity<byte[]> resp = restTemplate.exchange(zipUrl, HttpMethod.GET, HttpEntity.EMPTY, byte[].class);
            if (resp == null || !resp.getStatusCode().is2xxSuccessful()) {
                throw new RuntimeException("Failed to download zip: " + (resp == null ? "null" : resp.getStatusCode().value()));
            }
            byte[] zipBytes = resp.getBody();
            if (zipBytes == null || zipBytes.length == 0) throw new RuntimeException("Downloaded zip empty");

            try (ZipInputStream zis = new ZipInputStream(new java.io.ByteArrayInputStream(zipBytes))) {
                ZipEntry entry;
                while ((entry = zis.getNextEntry()) != null) {
                    String name = entry.getName().toLowerCase();
                    if (entry.isDirectory()) { zis.closeEntry(); continue; }
                    if (name.endsWith(".md") || name.endsWith(".markdown") || name.endsWith(".txt")) {
                        byte[] buf = zis.readAllBytes();
                        return new String(buf);
                    }
                    if (name.endsWith(".json")) {
                        byte[] buf = zis.readAllBytes();
                        String jsonText = new String(buf);
                        JsonNode root = objectMapper.readTree(jsonText);
                        if (root.has("markdown")) return root.get("markdown").asText();
                        if (root.has("text")) return root.get("text").asText();
                        if (root.has("content")) return root.get("content").asText();
                        return jsonText;
                    }
                    zis.closeEntry();
                }
            }
            throw new RuntimeException("No markdown/text/json found in zip");
        } catch (Exception e) {
            throw new RuntimeException("downloadZipAndExtractMarkdown failed: " + e.getMessage(), e);
        }
    }
}
