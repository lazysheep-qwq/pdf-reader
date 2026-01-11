package com.theninth.pdf_reader_mineru.entity;

import jakarta.persistence.*;
import java.sql.Timestamp;
import java.io.Serializable;

@Entity
@Table(name = "chat_message")
public class ChatMessage implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "msg_id")
    private Integer msgId;

    @Column(name = "chat_id", nullable = false)
    private Integer chatId;

    @Column(nullable = false)
    private String sender;

    @Column(nullable = false, columnDefinition = "LONGTEXT")
    private String message;

    @Column(nullable = false)
    private Timestamp timestamp;

    // getters / setters
    public Integer getMsgId() {
        return msgId;
    }
    public void setMsgId(Integer msgId) {
        this.msgId = msgId;
    }

    public Integer getChatId() {
        return chatId;
    }
    public void setChatId(Integer chatId) {
        this.chatId = chatId;
    }

    public String getSender() {
        return sender;
    }
    public void setSender(String sender) {
        this.sender = sender;
    }

    public String getMessage() {
        return message;
    }
    public void setMessage(String message) {
        this.message = message;
    }

    public Timestamp getTimestamp() {
        return timestamp;
    }
    public void setTimestamp(Timestamp timestamp) {
        this.timestamp = timestamp;
    }
}
