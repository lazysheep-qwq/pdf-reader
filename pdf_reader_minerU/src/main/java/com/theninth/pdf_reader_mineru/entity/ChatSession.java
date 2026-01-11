package com.theninth.pdf_reader_mineru.entity;

import jakarta.persistence.*;
import java.sql.Timestamp;

@Entity
@Table(name = "chat_session")
public class ChatSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "chat_id")
    private Integer chatId;

    @Column(name = "uid")
    private Integer uid;

    // 映射到数据库列 pdf_id
    @Column(name = "pdf_id")
    private Integer pdfId;

    @Column(name = "title")
    private String title;

    @Column(name = "state")
    private String state;

    // 数据库列名为 `update`，但我们在Java中用 updated 更语义化
    @Column(name = "`update`") // 使用反引号确保保留字能被正确映射
    private Timestamp updated;

    // ----- getter / setter -----
    public Integer getChatId() { return chatId; }
    public void setChatId(Integer chatId) { this.chatId = chatId; }

    public Integer getUid() { return uid; }
    public void setUid(Integer uid) { this.uid = uid; }

    public Integer getPdfId() { return pdfId; }
    public void setPdfId(Integer pdfId) { this.pdfId = pdfId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public Timestamp getUpdated() { return updated; }
    public void setUpdated(Timestamp updated) { this.updated = updated; }

    @Override
    public String toString() {
        return "ChatSession{" +
                "chatId=" + chatId +
                ", uid=" + uid +
                ", pdfId=" + pdfId +
                ", title='" + title + '\'' +
                ", state='" + state + '\'' +
                ", updated=" + updated +
                '}';
    }
}
