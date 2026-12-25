package com.krikbuzz.controller;

import com.krikbuzz.dto.ChatMessageDto;
import com.krikbuzz.dto.ChatMessagesResponse;
import com.krikbuzz.dto.ChatRequest;
import com.krikbuzz.security.AuthUser;
import com.krikbuzz.service.ChatService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Fan chat (rule M5). */
@RestController
@RequestMapping("/api/matches/{id}/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    /**
     * Contract: POST /api/matches/:id/chat {text}. Needs a token.
     * 201 = sent, 429 = too fast, 422 = blocked by moderation.
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ChatMessageDto send(@PathVariable String id,
                               @Valid @RequestBody ChatRequest request,
                               @AuthenticationPrincipal AuthUser authUser) {
        return chatService.post(id, authUser.id(), request.text());
    }

    /** The latest messages, so a fan who opens the page sees the chat so far. Public, like all GETs. */
    @GetMapping
    public ChatMessagesResponse latest(@PathVariable String id) {
        return new ChatMessagesResponse(chatService.latest(id));
    }
}
