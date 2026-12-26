package com.krikbuzz.controller;

import com.krikbuzz.component.AskRateLimiter;
import com.krikbuzz.dto.AskRequest;
import com.krikbuzz.dto.AskResponse;
import com.krikbuzz.dto.CommentaryResponse;
import com.krikbuzz.exception.ApiException;
import com.krikbuzz.service.AskService;
import com.krikbuzz.service.CommentaryService;
import com.krikbuzz.service.MatchService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** AI features (rule M6): commentary lines and "Ask the match". */
@RestController
@RequestMapping("/api/matches/{id}")
public class AiController {

    private final CommentaryService commentaryService;
    private final AskService askService;
    private final MatchService matchService;
    private final AskRateLimiter askRateLimiter;

    public AiController(CommentaryService commentaryService, AskService askService, MatchService matchService,
                        AskRateLimiter askRateLimiter) {
        this.commentaryService = commentaryService;
        this.askService = askService;
        this.matchService = matchService;
        this.askRateLimiter = askRateLimiter;
    }

    /** Lines for balls after since. The page asks once when it opens; new lines then come on the WebSocket. */
    @GetMapping("/commentary")
    public CommentaryResponse commentary(@PathVariable String id, @RequestParam(defaultValue = "0") long since) {
        matchService.findMatch(id);
        return new CommentaryResponse(commentaryService.since(id, since));
    }

    /** Contract: POST /api/matches/:id/ask {question} → { "answer": "..." }. No login needed. */
    @PostMapping("/ask")
    public AskResponse ask(@PathVariable String id, @Valid @RequestBody AskRequest request,
                           HttpServletRequest http) {
        if (!askRateLimiter.tryAcquire(clientIp(http), System.currentTimeMillis())) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Slow down: you can ask 10 questions in 30 seconds");
        }
        return new AskResponse(askService.answer(id, request.question()));
    }

    /**
     * The asker's IP. On Render a proxy sits in front, so the real IP is in X-Forwarded-For.
     * We take the LAST address: that one is added by Render's proxy. The first ones are written
     * by the browser and could be faked to dodge the limit.
     */
    static String clientIp(HttpServletRequest http) {
        String forwarded = http.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            String[] parts = forwarded.split(",");
            return parts[parts.length - 1].trim();
        }
        return http.getRemoteAddr();
    }
}
