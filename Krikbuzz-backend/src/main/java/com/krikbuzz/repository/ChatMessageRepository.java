package com.krikbuzz.repository;

import com.krikbuzz.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Talks to the "chat_messages" table. */
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    /** The newest 50 messages of a match, newest first (the service flips them). */
    List<ChatMessage> findTop50ByMatchIdOrderByIdDesc(String matchId);
}
