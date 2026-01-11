package com.theninth.pdf_reader_mineru.dto;

public class UploadResponse {
    private Integer id;
    private String name;
    private String downloadUrl;
    private String previewUrl;
    private String status;

    public UploadResponse() {}

    public UploadResponse(Integer id, String name, String downloadUrl, String previewUrl, String status) {
        this.id = id; this.name = name; this.downloadUrl = downloadUrl; this.previewUrl = previewUrl; this.status = status;
    }

    // getters/setters
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDownloadUrl() { return downloadUrl; }
    public void setDownloadUrl(String downloadUrl) { this.downloadUrl = downloadUrl; }
    public String getPreviewUrl() { return previewUrl; }
    public void setPreviewUrl(String previewUrl) { this.previewUrl = previewUrl; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
