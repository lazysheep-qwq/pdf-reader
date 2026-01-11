package com.theninth.pdf_reader_mineru.repository;

import com.theninth.pdf_reader_mineru.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Integer> {
    // 注意驼峰命名：findByChatIdOrderByTimestampAsc
    List<ChatMessage> findByChatIdOrderByTimestampAsc(Integer chatId);

    List<ChatMessage> findAllByChatIdIn(List<Integer> chatIds);
}
