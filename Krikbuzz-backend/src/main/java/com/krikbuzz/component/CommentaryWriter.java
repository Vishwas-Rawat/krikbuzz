package com.krikbuzz.component;

import com.krikbuzz.dto.BallDto;
import com.krikbuzz.dto.BallSavedEvent;
import com.krikbuzz.dto.CommentaryDto;
import com.krikbuzz.dto.CommentaryReadyEvent;
import com.krikbuzz.service.CommentaryService;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Writes the commentary line for every ball ON THE SIDE (rule M6a: never block the live feed).
 *
 * The ball is saved and sent to fans first. Only after that (after commit) this class gets the
 * ball and hands it to its own worker thread. The worker asks the AI, saves the line, and the
 * hub sends it as a separate "commentary" message. If the AI takes 3 seconds, the balls don't wait.
 *
 * The queue holds at most 5 balls. If the AI is so slow that it fills up, the next ball gets the
 * template line at once instead of waiting in a long line.
 *
 * Late balls skip the AI too: if 2 newer balls have already come by the time the worker reaches a
 * ball, its line would show up long after the ball. So that ball gets the template at once and the
 * worker catches up with the live match.
 */
@Component
public class CommentaryWriter {

    private static final Logger log = LoggerFactory.getLogger(CommentaryWriter.class);

    private final CommentaryService commentaryService;
    private final MatchSocketHub hub;
    private final AiBudget budget;
    private final ApplicationEventPublisher events;

    // 1 worker thread, a waiting line of 5. Full → RejectedExecutionException (handled below).
    private final ThreadPoolExecutor worker = new ThreadPoolExecutor(
            1, 1, 0, TimeUnit.SECONDS, new ArrayBlockingQueue<>(5),
            r -> new Thread(r, "commentary"));

    /** How many newer balls may already be out before a ball is "too late" for the AI. */
    static final int MAX_BEHIND = 2;

    /** Newest ball seq seen for each match, e.g. { "m1": 57 }. */
    private final Map<String, Long> latestSeq = new ConcurrentHashMap<>();

    public CommentaryWriter(CommentaryService commentaryService, MatchSocketHub hub, AiBudget budget,
                            ApplicationEventPublisher events) {
        this.commentaryService = commentaryService;
        this.hub = hub;
        this.budget = budget;
        this.events = events;
    }

    /** Runs after the ball's transaction commits, on the simulator's thread. Only hands the job over. */
    @TransactionalEventListener
    public void onBallSaved(BallSavedEvent event) {
        BallDto ball = event.ball();
        latestSeq.merge(ball.matchId(), ball.seq(), Math::max);
        try {
            worker.execute(() -> write(ball, true));
        } catch (RejectedExecutionException e) {
            // Waiting line is full (AI very slow): template now, no AI
            write(ball, false);
        }
    }

    private void write(BallDto ball, boolean aiAllowed) {
        try {
            // Use the AI only if someone is watching and we still have budget. Nobody watching → template.
            long latest = latestSeq.getOrDefault(ball.matchId(), ball.seq());
            if (aiAllowed && tooLate(latest, ball.seq())) {
                log.debug("Commentary for ball {}: template (ball is {} behind)", ball.seq(), latest - ball.seq());
                aiAllowed = false;
            }
            boolean useAi = aiAllowed && hub.fanCount(ball.matchId()) > 0 && budget.tryUse(System.currentTimeMillis());
            CommentaryService.Line line = commentaryService.lineFor(ball, useAi);
            Optional<CommentaryDto> saved = commentaryService.save(ball, line);
            if (saved.isPresent()) {
                events.publishEvent(new CommentaryReadyEvent(saved.get()));
            }
        } catch (Exception e) {
            // A commentary problem must never affect the match
            log.warn("Commentary for ball {} failed: {}", ball.seq(), e.getMessage());
        }
    }

    /** Ball 50 when ball 52 is already out → too late (2 behind). Ball 51 → still fine (1 behind). */
    static boolean tooLate(long latestSeq, long ballSeq) {
        return latestSeq - ballSeq >= MAX_BEHIND;
    }

    @PreDestroy
    void stop() {
        worker.shutdownNow();
    }
}
