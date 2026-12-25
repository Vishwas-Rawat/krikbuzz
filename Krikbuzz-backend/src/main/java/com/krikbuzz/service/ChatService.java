package com.krikbuzz.service;

import com.krikbuzz.component.ChatRateLimiter;
import com.krikbuzz.dto.ChatMessageDto;
import com.krikbuzz.dto.ChatPostedEvent;
import com.krikbuzz.entity.ChatMessage;
import com.krikbuzz.entity.User;
import com.krikbuzz.exception.ApiException;
import com.krikbuzz.repository.ChatMessageRepository;
import com.krikbuzz.repository.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Fan chat (rule M5): send a message (rate limit + moderation), read the latest messages. */
@Service
public class ChatService {

    private final ChatMessageRepository chatMessageRepository;
    private final UserRepository userRepository;
    private final MatchService matchService;
    private final ChatRateLimiter rateLimiter;
    private final ModerationService moderationService;
    private final ApplicationEventPublisher events;

    public ChatService(ChatMessageRepository chatMessageRepository, UserRepository userRepository,
                       MatchService matchService, ChatRateLimiter rateLimiter,
                       ModerationService moderationService, ApplicationEventPublisher events) {
        this.chatMessageRepository = chatMessageRepository;
        this.userRepository = userRepository;
        this.matchService = matchService;
        this.rateLimiter = rateLimiter;
        this.moderationService = moderationService;
        this.events = events;
    }

    /**
     * POST /chat. Checks in this order:
     * match exists (404) → not too fast (429) → not abusive (422) → save → send to every fan.
     * Not @Transactional on purpose: the AI check can take a second, and we don't want to hold
     * a database connection while waiting. save() runs its own short transaction.
     */
    public ChatMessageDto post(String matchId, Long userId, String rawText) {
        String text = rawText.trim();
        matchService.findMatch(matchId);

        // Counted before moderation: a blocked message still counts, so nobody can spam the AI
        if (!rateLimiter.tryAcquire(userId, System.currentTimeMillis())) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Slow down: you can send 5 messages in 10 seconds");
        }
        if (!moderationService.isAllowed(text)) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Message blocked: please keep the chat friendly");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Log in to chat"));
        ChatMessage saved = chatMessageRepository.save(new ChatMessage(matchId, userId, text));
        ChatMessageDto dto = toDto(saved, user);
        events.publishEvent(new ChatPostedEvent(dto));
        return dto;
    }

    /** GET /chat: the latest 50 messages, oldest first (the order a chat screen shows them). */
    public List<ChatMessageDto> latest(String matchId) {
        matchService.findMatch(matchId);
        List<ChatMessage> newestFirst = chatMessageRepository.findTop50ByMatchIdOrderByIdDesc(matchId);

        // Names and avatars in one query, not one per message
        List<Long> userIds = new ArrayList<>();
        for (ChatMessage message : newestFirst) {
            userIds.add(message.getUserId());
        }
        Map<Long, User> users = new HashMap<>();
        for (User user : userRepository.findAllById(userIds)) {
            users.put(user.getId(), user);
        }

        List<ChatMessageDto> oldestFirst = new ArrayList<>();
        for (int i = newestFirst.size() - 1; i >= 0; i--) {
            ChatMessage message = newestFirst.get(i);
            oldestFirst.add(toDto(message, users.get(message.getUserId())));
        }
        return oldestFirst;
    }

    private ChatMessageDto toDto(ChatMessage message, User user) {
        String name = user == null ? "Fan" : user.getDisplayName();
        String avatar = user == null ? null : user.getAvatar();
        return new ChatMessageDto("chat", message.getId(), message.getMatchId(), message.getUserId(),
                name, avatar, message.getText(), message.getCreatedAt());
    }
}
