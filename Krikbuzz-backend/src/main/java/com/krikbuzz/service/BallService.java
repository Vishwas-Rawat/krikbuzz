package com.krikbuzz.service;

import com.krikbuzz.dto.BallDto;
import com.krikbuzz.dto.BallSavedEvent;
import com.krikbuzz.dto.NewBall;
import com.krikbuzz.entity.Ball;
import com.krikbuzz.entity.Match;
import com.krikbuzz.exception.ApiException;
import com.krikbuzz.repository.BallRepository;
import com.krikbuzz.repository.MatchRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Saving balls with a seq number, and reading the balls a fan missed. */
@Service
public class BallService {

    private final BallRepository ballRepository;
    private final MatchRepository matchRepository;
    private final MatchService matchService;
    private final ApplicationEventPublisher events;
    private final PredictionService predictionService;

    public BallService(BallRepository ballRepository, MatchRepository matchRepository, MatchService matchService,
                       ApplicationEventPublisher events, PredictionService predictionService) {
        this.ballRepository = ballRepository;
        this.matchRepository = matchRepository;
        this.matchService = matchService;
        this.events = events;
        this.predictionService = predictionService;
    }

    /** GET /balls?since=40 -> balls 41, 42, 43... in order. since below 0 is treated as 0. */
    @Transactional(readOnly = true)
    public List<BallDto> ballsSince(String matchId, long since) {
        matchService.findMatch(matchId); // 404 if the match doesn't exist
        List<Ball> balls = ballRepository.findByMatchIdAndSeqGreaterThanOrderBySeqAsc(matchId, Math.max(0, since));

        // Turn each Ball (database row) into a BallDto (JSON shape), one by one
        List<BallDto> result = new ArrayList<>();
        for (Ball ball : balls) {
            result.add(toBallDto(ball));
        }
        return result;
    }

    /**
     * Saves a new ball with the next seq (last seq + 1). The simulator will call this.
     * The match row is locked first, so two balls saved at the same moment wait for each
     * other and can't get the same seq. The UNIQUE (match_id, seq) rule is the safety net.
     */
    @Transactional
    public BallDto addBall(String matchId, NewBall input) {
        Match match = matchRepository.findByIdForUpdate(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Match not found"));

        // Next seq = last ball's seq + 1. First ball of the match gets 1.
        long nextSeq = 1;
        Optional<Ball> lastBall = ballRepository.findTopByMatchIdOrderBySeqDesc(matchId);
        if (lastBall.isPresent()) {
            nextSeq = lastBall.get().getSeq() + 1;
        }

        Ball ball = new Ball(matchId, nextSeq, match.getCurrentGameNo(), input.innings(), input.over(),
                input.runs(), input.extra(), input.wicket(), input.batter(), input.bowler());
        Ball savedBall = ballRepository.save(ball);
        BallDto saved = toBallDto(savedBall);

        // Tell the WebSocket hub. It sends the ball to fans only AFTER this transaction commits,
        // so a fan never gets a ball that isn't in the database yet.
        events.publishEvent(new BallSavedEvent(saved));

        // If this ball finished an over, score the predictions for it (same transaction)
        predictionService.afterBallSaved(matchId, lastBall.orElse(null), savedBall);
        return saved;
    }

    /**
     * Turns a Ball (database row) into a BallDto (the JSON shape).
     * Public because the WebSocket will send the same shape later.
     */
    public BallDto toBallDto(Ball ball) {
        String extra = null; // null = normal ball
        if (ball.getExtraType() != null) {
            extra = ball.getExtraType().name().toLowerCase(); // "wd" or "nb"
        }
        return new BallDto(
                "ball",                 // the contract needs "type": "ball"
                ball.getSeq(),
                ball.getMatchId(),
                ball.getGameNo(),
                ball.getInnings(),
                ball.getOverNo(),
                ball.getRuns(),
                extra,
                ball.isWicket(),
                ball.getBatter(),
                ball.getBowler(),
                ball.getCreatedAt()
        );
    }
}
