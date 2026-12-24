package com.krikbuzz.service;

import com.krikbuzz.dto.MatchDto;
import com.krikbuzz.dto.ScoreboardDto;
import com.krikbuzz.entity.Ball;
import com.krikbuzz.entity.Match;
import com.krikbuzz.exception.ApiException;
import com.krikbuzz.repository.BallRepository;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.util.ScoreCalculator;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Matches and their live scoreboard. */
@Service
public class MatchService {

    private final MatchRepository matchRepository;
    private final BallRepository ballRepository;

    public MatchService(MatchRepository matchRepository, BallRepository ballRepository) {
        this.matchRepository = matchRepository;
        this.ballRepository = ballRepository;
    }

    @Transactional(readOnly = true)
    public List<MatchDto> listMatches() {
        List<MatchDto> result = new ArrayList<>();
        for (Match match : matchRepository.findAll()) {
            result.add(toDto(match));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public MatchDto getMatch(String matchId) {
        return toDto(findMatch(matchId));
    }

    /** Throws 404 if the match does not exist. Used by other services too. */
    public Match findMatch(String matchId) {
        return matchRepository.findById(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Match not found"));
    }

    /** Result of the game before the current one. null while game 1 is being played. */
    private String lastResult(Match match) {
        int previousGame = match.getCurrentGameNo() - 1;
        if (previousGame < 1) {
            return null;
        }
        List<Ball> balls = ballRepository.findByMatchIdAndGameNoOrderBySeqAsc(match.getId(), previousGame);
        return ScoreCalculator.result(balls, match.getOversPerInnings(), match.getTeamA(), match.getTeamB());
    }

    private MatchDto toDto(Match match) {
        // Score = only the balls of the game being played now (the demo loops game 1, 2, 3...)
        List<Ball> gameBalls = ballRepository.findByMatchIdAndGameNoOrderBySeqAsc(
                match.getId(), match.getCurrentGameNo());
        ScoreboardDto score = ScoreCalculator.score(gameBalls, match.getCurrentGameNo());
        // Seq of the newest ball, or 0 if no ball is bowled yet
        long lastSeq = 0;
        Optional<Ball> lastBall = ballRepository.findTopByMatchIdOrderBySeqDesc(match.getId());
        if (lastBall.isPresent()) {
            lastSeq = lastBall.get().getSeq();
        }
        return new MatchDto(
                match.getId(),
                match.getTeamA(),
                match.getTeamB(),
                match.getStatus().name().toLowerCase(),   // "live" or "ended"
                match.getOversPerInnings(),
                lastSeq,
                score,
                lastResult(match)
        );
    }
}
