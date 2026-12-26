package com.krikbuzz.service;

import com.krikbuzz.component.AiClient;
import com.krikbuzz.dto.BallDto;
import com.krikbuzz.dto.CommentaryDto;
import com.krikbuzz.entity.Ball;
import com.krikbuzz.entity.Commentary;
import com.krikbuzz.entity.CommentarySource;
import com.krikbuzz.repository.BallRepository;
import com.krikbuzz.repository.CommentaryRepository;
import com.krikbuzz.util.CommentaryTemplates;
import com.krikbuzz.util.NumberGuard;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * One line of commentary per ball (rule M6a), from the ball data only.
 * AI first; our template when the AI is off, busy, out of budget, or wrote a wrong number.
 */
@Service
public class CommentaryService {

    private static final Logger log = LoggerFactory.getLogger(CommentaryService.class);

    private static final String RULES = """
            You are a live cricket commentator. Write about this ball in the length the user message asks for.
            Use only the facts given. Do not add scores, totals, records, speeds or any number that is not
            in the facts. Describe only what the facts say happened: 0 runs means no run and no boundary,
            a wicket means the batter is out. Don't always mention the over. Never reuse the wording of
            the previous line.
            No hashtags, no emojis, no quotes. Reply with the line only.
            """;

    /** A different mood for each ball (picked by seq), so the feed doesn't sound the same. */
    private static final String[] STYLES = {
            "excited", "calm and simple", "about the bowler", "about the batter", "dramatic", "light and funny"
    };

    /** 0.9 = varied wording. (Moderation and Ask use 0: there we want the exact same answer.) */
    private static final double TEMPERATURE = 0.9;

    /** The last line written for each match, so the AI can be told not to repeat it. */
    private final Map<String, String> lastLine = new ConcurrentHashMap<>();

    private final AiClient aiClient;
    private final BallRepository ballRepository;
    private final CommentaryRepository commentaryRepository;

    /** The commentary AI (Gemini), not the main one: see AiConfig. */
    public CommentaryService(@Qualifier("commentaryAiClient") AiClient aiClient,
                             BallRepository ballRepository, CommentaryRepository commentaryRepository) {
        this.aiClient = aiClient;
        this.ballRepository = ballRepository;
        this.commentaryRepository = commentaryRepository;
    }

    /** The line we'll save: text + who wrote it. */
    public record Line(String text, CommentarySource source) {
    }

    /** The facts the AI gets: only this ball. Example: "Over 3. Bowler Pat Cummins to Rohit Sharma. 4 runs." */
    static String ballFacts(BallDto ball) {
        String what;
        if (ball.wicket()) {
            what = "WICKET, the batter is out";
        } else if ("wd".equals(ball.extra())) {
            what = "a wide, " + ball.runs() + " extra runs";
        } else if ("nb".equals(ball.extra())) {
            what = "a no-ball, " + ball.runs() + " extra runs";
        } else {
            what = ball.runs() + " runs";
        }
        return "Over " + ball.over() + ". Bowler " + ball.bowler() + " to batter " + ball.batter() + ": " + what + ".";
    }

    /** useAi = false → template straight away (no fans watching, or budget used up). */
    public Line lineFor(BallDto ball, boolean useAi) {
        if (useAi) {
            String facts = ballFacts(ball);
            String style = STYLES[(int) (ball.seq() % STYLES.length)];
            String previous = lastLine.getOrDefault(ball.matchId(), "none");
            // Only facts has numbers for the guard; style and previous line are just hints
            // Big moments (four, six, wicket) get two sentences; every other ball one short line
            boolean big = ball.wicket() || (ball.extra() == null && (ball.runs() == 4 || ball.runs() == 6));
            String length = big ? "Two short, excited sentences (max 35 words in total)." : "One short line (max 20 words).";
            String prompt = facts + "\nLength: " + length + "\nStyle: " + style + ".\nPrevious line (don't repeat it): " + previous;
            String ai = aiClient.complete(RULES, prompt, 300, TEMPERATURE);
            log.debug("Commentary for ball {}: {}", ball.seq(), ai == null ? "template (AI gave nothing)" : "AI");
            if (ai != null) {
                String clean = ai.replace("\n", " ").replace("\"", "").trim();
                // Guard: too long, or a number that isn't in the ball data → don't trust it
                // 280: fits the 300-character column with room to spare
                if (!clean.isEmpty() && clean.length() <= 280 && NumberGuard.onlyKnownNumbers(clean, facts)) {
                    lastLine.put(ball.matchId(), clean);
                    return new Line(clean, CommentarySource.AI);
                }
            }
        }
        return new Line(CommentaryTemplates.lineFor(ball), CommentarySource.FALLBACK);
    }

    /** Saves the line for a ball. Empty if the ball isn't found or already has a line (ball_id is UNIQUE). */
    @Transactional
    public Optional<CommentaryDto> save(BallDto ball, Line line) {
        Optional<Ball> stored = ballRepository.findByMatchIdAndSeq(ball.matchId(), ball.seq());
        if (stored.isEmpty() || commentaryRepository.findByBallId(stored.get().getId()).isPresent()) {
            return Optional.empty();
        }
        commentaryRepository.save(new Commentary(stored.get().getId(), line.text(), line.source()));
        return Optional.of(new CommentaryDto("commentary", ball.matchId(), ball.seq(), line.text(), line.source().name()));
    }

    /** At most this many recent balls per GET, so since=0 can't load the whole match (47,000+ balls). */
    static final int MAX_LINES = 120;

    /** GET /commentary?since=40 → lines of balls 41, 42 ... (a ball whose line isn't ready yet is skipped). */
    @Transactional(readOnly = true)
    public List<CommentaryDto> since(String matchId, long since) {
        long from = Math.max(0, since);
        Optional<Ball> newest = ballRepository.findTopByMatchIdOrderBySeqDesc(matchId);
        if (newest.isPresent()) {
            from = Math.max(from, newest.get().getSeq() - MAX_LINES);
        }
        List<Ball> balls = ballRepository.findByMatchIdAndSeqGreaterThanOrderBySeqAsc(matchId, from);
        List<Long> ids = new ArrayList<>();
        for (Ball b : balls) {
            ids.add(b.getId());
        }
        // All lines in one query, then match them to balls by id
        Map<Long, Commentary> byBall = new HashMap<>();
        for (Commentary c : commentaryRepository.findByBallIdIn(ids)) {
            byBall.put(c.getBallId(), c);
        }
        List<CommentaryDto> result = new ArrayList<>();
        for (Ball b : balls) {
            Commentary c = byBall.get(b.getId());
            if (c != null) {
                result.add(new CommentaryDto("commentary", matchId, b.getSeq(), c.getText(), c.getSource().name()));
            }
        }
        return result;
    }
}
