package com.theninth.pdf_reader_mineru.repository;

import com.theninth.pdf_reader_mineru.entity.ChatSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ChatSessionRepository extends JpaRepository<ChatSession, Integer> {
    List<ChatSession> findByPdfIdOrderByUpdatedDesc(Integer pdfId);
    Optional<ChatSession> findTopByPdfIdOrderByUpdatedDesc(Integer id);
    List<ChatSession> findByPdfId(Integer pdfId);
    }
