package com.krikbuzz.component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.dto.BallDto;
import com.krikbuzz.dto.BallSavedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.socket.TextMessage;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps the list of connected fans per match and sends every new ball to all of them.
 * Rule M3: fan-out within 1 second.
 */
@Component
public class MatchSocketHub {

    private static final Logger log = LoggerFactory.getLogger(MatchSocketHub.class);

    /** matchId -> fans watching it. Concurrent: fans join and leave on many threads. */
    private final Map<String, Set<FanConnection>> fansByMatch = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper;

    public MatchSocketHub(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public void join(String matchId, FanConnection fan) {
        fansByMatch.computeIfAbsent(matchId, id -> ConcurrentHashMap.newKeySet()).add(fan);
    }

    public void leave(String matchId, FanConnection fan) {
        Set<FanConnection> fans = fansByMatch.get(matchId);
        if (fans != null) {
            fans.remove(fan);
        }
    }

    public int fanCount(String matchId) {
        Set<FanConnection> fans = fansByMatch.get(matchId);
        return fans == null ? 0 : fans.size();
    }

    /** Turns a ball into the JSON text message fans get. */
    public TextMessage toMessage(BallDto ball) throws JsonProcessingException {
        return new TextMessage(objectMapper.writeValueAsString(ball));
    }

    /**
     * Runs after the ball's transaction has committed (so the ball is surely in the database).
     * The JSON is made ONCE and the same message goes to every fan.
     */
    @TransactionalEventListener
    public void onBallSaved(BallSavedEvent event) {
        BallDto ball = event.ball();
        Set<FanConnection> fans = fansByMatch.get(ball.matchId());
        if (fans == null || fans.isEmpty()) {
            return;
        }
        TextMessage message;
        try {
            message = toMessage(ball);
        } catch (JsonProcessingException e) {
            log.warn("Could not turn ball {} into JSON: {}", ball.seq(), e.getMessage());
            return;
        }
        for (FanConnection fan : fans) {
            try {
                fan.sendLive(ball.seq(), message);
            } catch (Exception e) {
                // One broken or slow fan must not stop the others. They will reconnect with ?since=
                log.debug("Dropping a fan of {}: {}", ball.matchId(), e.getMessage());
                leave(ball.matchId(), fan);
            }
        }
    }
}
