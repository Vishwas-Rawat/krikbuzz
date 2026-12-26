package com.krikbuzz.component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.dto.BallDto;
import com.krikbuzz.dto.BallSavedEvent;
import com.krikbuzz.dto.ChatPostedEvent;
import com.krikbuzz.dto.CommentaryReadyEvent;
import com.krikbuzz.dto.LeaderboardChangedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.socket.TextMessage;

import jakarta.annotation.PreDestroy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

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

    /**
     * Sender threads. Fans are split between them, so one slow fan only slows the fans on
     * its own thread, and many fans are sent to at the same time instead of one by one.
     * Each thread works through its queue in order, and a fan always uses the same
     * thread, so every fan still gets its balls in seq order.
     */
    private static final int SENDER_THREADS = 8;
    private final List<ExecutorService> senders = new ArrayList<>();

    public MatchSocketHub(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        for (int i = 0; i < SENDER_THREADS; i++) {
            final int number = i;
            senders.add(Executors.newSingleThreadExecutor(task -> {
                Thread thread = new Thread(task, "ws-sender-" + number);
                thread.setDaemon(true);
                return thread;
            }));
        }
    }

    /** App is shutting down: stop the sender threads. */
    @PreDestroy
    public void stopSenders() {
        for (ExecutorService sender : senders) {
            sender.shutdownNow();
        }
    }

    /** The same fan always gets the same sender thread (keeps its balls in order). */
    private ExecutorService senderFor(FanConnection fan) {
        return senders.get(Math.floorMod(fan.hashCode(), SENDER_THREADS));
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

    /**
     * After an over is scored (and committed): send the new leaderboard to every fan of the match.
     * Same sender thread per fan as the balls, so it arrives after the ball that ended the over.
     */
    @TransactionalEventListener
    public void onLeaderboardChanged(LeaderboardChangedEvent event) {
        String matchId = event.board().matchId();
        Set<FanConnection> fans = fansByMatch.get(matchId);
        if (fans == null || fans.isEmpty()) {
            return;
        }
        TextMessage message;
        try {
            message = new TextMessage(objectMapper.writeValueAsString(event.board()));
        } catch (JsonProcessingException e) {
            log.warn("Could not turn the leaderboard into JSON: {}", e.getMessage());
            return;
        }
        for (FanConnection fan : new ArrayList<>(fans)) {
            senderFor(fan).execute(() -> {
                try {
                    fan.sendOther(message);
                } catch (Exception e) {
                    leave(matchId, fan);
                }
            });
        }
    }

    /**
     * A chat message was saved: send it to every fan of the match. Same sender threads as balls.
     * fallbackExecution = true: ChatService saves without its own transaction (it doesn't
     * hold one open while the AI checks the message), so run even when there is no transaction.
     */
    @TransactionalEventListener(fallbackExecution = true)
    public void onChatPosted(ChatPostedEvent event) {
        String matchId = event.message().matchId();
        Set<FanConnection> fans = fansByMatch.get(matchId);
        if (fans == null || fans.isEmpty()) {
            return;
        }
        TextMessage message;
        try {
            message = new TextMessage(objectMapper.writeValueAsString(event.message()));
        } catch (JsonProcessingException e) {
            log.warn("Could not turn a chat message into JSON: {}", e.getMessage());
            return;
        }
        for (FanConnection fan : new ArrayList<>(fans)) {
            senderFor(fan).execute(() -> {
                try {
                    fan.sendOther(message);
                } catch (Exception e) {
                    leave(matchId, fan);
                }
            });
        }
    }

    /**
     * A commentary line is ready (rule M6a): send it to the match's fans as its own
     * "commentary" message. It comes a moment after its ball; the ball never waited for it.
     * fallbackExecution = true: the line is saved on the commentary thread, outside a transaction.
     */
    @TransactionalEventListener(fallbackExecution = true)
    public void onCommentaryReady(CommentaryReadyEvent event) {
        String matchId = event.line().matchId();
        Set<FanConnection> fans = fansByMatch.get(matchId);
        if (fans == null || fans.isEmpty()) {
            return;
        }
        TextMessage message;
        try {
            message = new TextMessage(objectMapper.writeValueAsString(event.line()));
        } catch (JsonProcessingException e) {
            log.warn("Could not turn a commentary line into JSON: {}", e.getMessage());
            return;
        }
        for (FanConnection fan : new ArrayList<>(fans)) {
            senderFor(fan).execute(() -> {
                try {
                    fan.sendOther(message);
                } catch (Exception e) {
                    leave(matchId, fan);
                }
            });
        }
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
        // Copy the set: fans may join or leave while we are sending
        List<FanConnection> targets = new ArrayList<>(fans);
        long start = System.nanoTime();
        AtomicInteger left = new AtomicInteger(targets.size());

        for (FanConnection fan : targets) {
            senderFor(fan).execute(() -> {
                try {
                    fan.sendLive(ball.seq(), message);
                } catch (Exception e) {
                    // One broken or slow fan must not stop the others. They will reconnect with ?since=
                    log.debug("Dropping a fan of {}: {}", ball.matchId(), e.getMessage());
                    leave(ball.matchId(), fan);
                } finally {
                    // The last send to finish logs how long the whole fan-out took
                    if (left.decrementAndGet() == 0) {
                        long ms = (System.nanoTime() - start) / 1_000_000;
                        log.info("Ball {} sent to {} fans in {} ms", ball.seq(), targets.size(), ms);
                    }
                }
            });
        }
    }
}
