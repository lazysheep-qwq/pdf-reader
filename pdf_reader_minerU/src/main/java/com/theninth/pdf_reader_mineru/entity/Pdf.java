package com.theninth.pdf_reader_mineru.entity;

import jakarta.persistence.*;
import java.sql.Timestamp;
import java.io.Serializable;

@Entity
@Table(name = "pdf")
public class Pdf implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false)
    private String name;

    @Column(name = "parent_folder_name", nullable = false)
    private String parentFolderName;

    @Column(nullable = false)
    private Integer uid;

    @Column(name = "download_url", nullable = false)
    private String downloadUrl;

    @Column(name = "preview_url", nullable = false)
    private String previewUrl;

    @Column(name = "upload_time")
    private Timestamp uploadTime;

    @Column(nullable = false)
    private String status;


    // getters/setters
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getParentFolderName() { return parentFolderName; }
    public void setParentFolderName(String parentFolderName) { this.parentFolderName = parentFolderName; }
    public Integer getUid() { return uid; }
    public void setUid(Integer uid) { this.uid = uid; }
    public String getDownloadUrl() { return downloadUrl; }
    public void setDownloadUrl(String downloadUrl) { this.downloadUrl = downloadUrl; }
    public String getPreviewUrl() { return previewUrl; }
    public void setPreviewUrl(String previewUrl) { this.previewUrl = previewUrl; }
    public Timestamp getUploadTime() { return uploadTime; }
    public void setUploadTime(Timestamp uploadTime) { this.uploadTime = uploadTime; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
