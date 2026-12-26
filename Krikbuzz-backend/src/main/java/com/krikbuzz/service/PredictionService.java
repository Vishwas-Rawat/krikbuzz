package com.krikbuzz.service;

import com.krikbuzz.dto.LeaderboardChangedEvent;
import com.krikbuzz.dto.LeaderboardEntry;
import com.krikbuzz.dto.LeaderboardResponse;
import com.krikbuzz.dto.PredictionDto;
import com.krikbuzz.dto.PredictionRequest;
import com.krikbuzz.dto.ScoreboardDto;
import com.krikbuzz.entity.Ball;
import com.krikbuzz.entity.Match;
import com.krikbuzz.entity.Prediction;
import com.krikbuzz.entity.User;
import com.krikbuzz.exception.ApiException;
import com.krikbuzz.repository.BallRepository;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.repository.PredictionRepository;
import com.krikbuzz.repository.PredictionRepository.LeaderboardRow;
import com.krikbuzz.repository.UserRepository;
import com.krikbuzz.util.PredictionRules;
import com.krikbuzz.util.PredictionRules.Slot;
import com.krikbuzz.util.ScoreCalculator;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Predictions (rule M4): place a guess, lock it when the over starts, score it after the over. */
@Service
public class PredictionService {

    private static final int LEADERBOARD_SIZE = 20;

    private final PredictionRepository predictionRepository;
    private final BallRepository ballRepository;
    private final MatchRepository matchRepository;
    private final UserRepository userRepository;
    private final MatchService matchService;
    private final ApplicationEventPublisher events;

    public PredictionService(PredictionRepository predictionRepository, BallRepository ballRepository,
                             MatchRepository matchRepository, UserRepository userRepository,
                             MatchService matchService, ApplicationEventPublisher events) {
        this.predictionRepository = predictionRepository;
        this.ballRepository = ballRepository;
        this.matchRepository = matchRepository;
        this.userRepository = userRepository;
        this.matchService = matchService;
        this.events = events;
    }

    /**
     * POST /predictions. The match row is locked (same lock as addBall), so a guess and the
     * first ball of that over can't slip past each other: one waits for the other.
     */
    @Transactional
    public PredictionDto place(Long userId, String matchId, PredictionRequest request) {
        String bucket = request.bucket().trim();
        if (!PredictionRules.isValidBucket(bucket)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "bucket must be 0-5, 6-10 or 11+");
        }
        Match match = matchRepository.findByIdForUpdate(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Match not found"));
        int gameNo = match.getCurrentGameNo();

        // Where is the game now? Worked out from the balls, like the scoreboard.
        List<Ball> gameBalls = ballRepository.findByMatchIdAndGameNoOrderBySeqAsc(matchId, gameNo);
        ScoreboardDto score = ScoreCalculator.score(gameBalls, gameNo);
        Ball lastBall = gameBalls.isEmpty() ? null : gameBalls.get(gameBalls.size() - 1);
        Slot open = PredictionRules.openOver(score, lastBall, match.getOversPerInnings());

        int innings = request.innings();
        int over = request.over();
        // In innings 2, a guess for over 1 of the next game is always allowed (see PredictionRules)
        boolean nextGameGuess = PredictionRules.isNextGameFirstOver(score, innings, over);

        if (!nextGameGuess && open == null) {
            throw new ApiException(HttpStatus.CONFLICT, "No more overs to predict in this game. Predictions open when the next game starts");
        }
        if (!nextGameGuess && (innings != open.innings() || over != open.over())) {
            boolean alreadyStarted = innings < open.innings() || (innings == open.innings() && over < open.over());
            if (alreadyStarted) {
                throw new ApiException(HttpStatus.CONFLICT, "Over has already started");
            }
            throw new ApiException(HttpStatus.CONFLICT,
                    "You can only predict the next over: innings " + open.innings() + ", over " + open.over());
        }
        // A guess for over 1 of the next game is saved with the next game's number
        int guessGame = nextGameGuess || open.nextGame() ? gameNo + 1 : gameNo;
        if (predictionRepository.existsByUserIdAndMatchIdAndGameNoAndInningsAndOverNo(userId, matchId, guessGame, innings, over)) {
            throw new ApiException(HttpStatus.CONFLICT, "You already predicted this over");
        }

        Prediction saved = predictionRepository.save(new Prediction(userId, matchId, guessGame, innings, over, bucket));
        return toDto(saved);
    }

    /** GET /predictions/me: my newest 20 guesses, with points once scored. */
    @Transactional(readOnly = true)
    public List<PredictionDto> myPredictions(Long userId, String matchId) {
        matchService.findMatch(matchId);
        List<PredictionDto> result = new ArrayList<>();
        for (Prediction p : predictionRepository.findTop20ByUserIdAndMatchIdOrderByIdDesc(userId, matchId)) {
            result.add(toDto(p));
        }
        return result;
    }

    /**
     * Called by BallService.addBall right after a ball is saved (same transaction).
     * Scores an over when it is finished:
     *  - its 6th legal ball was just bowled, or
     *  - the new ball belongs to another over (innings or game ended early).
     * Guesses for overs that were never bowled (innings ended early) get 0.
     * Each guess is scored once: only rows with points still NULL are touched.
     */
    public void afterBallSaved(String matchId, Ball previous, Ball added) {
        boolean changed = false;

        if (previous != null) {
            boolean sameOver = previous.getGameNo() == added.getGameNo()
                    && previous.getInnings() == added.getInnings()
                    && previous.getOverNo() == added.getOverNo();
            if (!sameOver) {
                changed |= scoreOver(matchId, previous.getGameNo(), previous.getInnings(), previous.getOverNo());
            }
            if (previous.getGameNo() != added.getGameNo()) {
                changed |= giveZero(predictionRepository.findByMatchIdAndGameNoAndPointsIsNull(matchId, previous.getGameNo()));
            } else if (previous.getInnings() != added.getInnings()) {
                changed |= giveZero(predictionRepository.findByMatchIdAndGameNoAndInningsAndPointsIsNull(
                        matchId, previous.getGameNo(), previous.getInnings()));
            }
        }

        if (added.isLegal() && legalBallsInOver(matchId, added) == 6) {
            changed |= scoreOver(matchId, added.getGameNo(), added.getInnings(), added.getOverNo());
        }

        if (changed) {
            // The hub sends this to every fan after the commit
            events.publishEvent(new LeaderboardChangedEvent(leaderboard(matchId)));
        }
    }

    /** GET /leaderboard: top 20 fans of this match, all games added up. */
    @Transactional(readOnly = true)
    public LeaderboardResponse leaderboard(String matchId) {
        matchService.findMatch(matchId);
        List<LeaderboardRow> rows = predictionRepository.leaderboard(matchId, PageRequest.of(0, LEADERBOARD_SIZE));

        // Names and avatars in one query, not one per fan
        List<Long> userIds = new ArrayList<>();
        for (LeaderboardRow row : rows) {
            userIds.add(row.getUserId());
        }
        Map<Long, User> users = new HashMap<>();
        for (User user : userRepository.findAllById(userIds)) {
            users.put(user.getId(), user);
        }

        List<LeaderboardEntry> entries = new ArrayList<>();
        int rank = 0;
        long previousPoints = -1;
        for (int i = 0; i < rows.size(); i++) {
            LeaderboardRow row = rows.get(i);
            long points = row.getTotalPoints();
            if (points != previousPoints) {
                rank = i + 1;          // same points = same rank: 10, 3, 3 -> ranks 1, 2, 2
                previousPoints = points;
            }
            User user = users.get(row.getUserId());
            String name = user == null ? "Fan" : user.getDisplayName();
            String avatar = user == null ? null : user.getAvatar();
            entries.add(new LeaderboardEntry(rank, row.getUserId(), name, avatar, points, row.getPredictionCount()));
        }
        return new LeaderboardResponse("leaderboard", matchId, entries);
    }

    /**
     * GET /leaderboard/me: my rank and points in this match, for a fan below the top 20.
     * Rank = fans with more points + 1, so it matches the leaderboard (same points = same rank).
     */
    @Transactional(readOnly = true)
    public LeaderboardEntry myRank(Long userId, String matchId) {
        matchService.findMatch(matchId);
        LeaderboardRow mine = predictionRepository.totalsFor(matchId, userId).orElse(null);
        if (mine == null) {
            return null;   // no guess yet, so not on the board
        }
        long points = mine.getTotalPoints();
        int rank = (int) predictionRepository.countFansAbove(matchId, points) + 1;
        User user = userRepository.findById(userId).orElse(null);
        String name = user == null ? "Fan" : user.getDisplayName();
        String avatar = user == null ? null : user.getAvatar();
        return new LeaderboardEntry(rank, userId, name, avatar, points, mine.getPredictionCount());
    }

    /** Scores the open guesses of one finished over. Returns true if any were scored. */
    private boolean scoreOver(String matchId, int gameNo, int innings, int overNo) {
        List<Prediction> open = predictionRepository
                .findByMatchIdAndGameNoAndInningsAndOverNoAndPointsIsNull(matchId, gameNo, innings, overNo);
        if (open.isEmpty()) {
            return false;
        }
        int runs = 0;
        for (Ball ball : ballRepository.findByMatchIdAndGameNoAndInningsAndOverNo(matchId, gameNo, innings, overNo)) {
            runs += ball.getRuns();   // extras count, like the scoreboard
        }
        String actual = PredictionRules.bucketFor(runs);
        for (Prediction p : open) {
            p.setPoints(PredictionRules.points(p.getBucket(), actual));
        }
        return true;
    }

    /** Guesses for overs that were never bowled: 0 points, so nothing stays unscored. */
    private boolean giveZero(List<Prediction> open) {
        for (Prediction p : open) {
            p.setPoints(0);
        }
        return !open.isEmpty();
    }

    private int legalBallsInOver(String matchId, Ball ball) {
        int legal = 0;
        for (Ball b : ballRepository.findByMatchIdAndGameNoAndInningsAndOverNo(
                matchId, ball.getGameNo(), ball.getInnings(), ball.getOverNo())) {
            if (b.isLegal()) {
                legal++;
            }
        }
        return legal;
    }

    private PredictionDto toDto(Prediction p) {
        return new PredictionDto(p.getId(), p.getMatchId(), p.getGameNo(), p.getInnings(), p.getOverNo(),
                p.getBucket(), p.getPoints(), p.getCreatedAt());
    }
}
