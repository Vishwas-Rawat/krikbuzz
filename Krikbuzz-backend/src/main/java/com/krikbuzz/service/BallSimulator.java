package com.krikbuzz.service;

import com.krikbuzz.dto.BallDto;
import com.krikbuzz.dto.NewBall;
import com.krikbuzz.entity.Ball;
import com.krikbuzz.entity.ExtraType;
import com.krikbuzz.entity.Match;
import com.krikbuzz.exception.ApiException;
import com.krikbuzz.repository.BallRepository;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.util.GameState;
import com.krikbuzz.util.Squads;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Random;

/** Makes one random but realistic ball and saves it. Also starts a new game when asked. */
@Service
public class BallSimulator {

    private static final Logger log = LoggerFactory.getLogger(BallSimulator.class);

    private final MatchRepository matchRepository;
    private final BallRepository ballRepository;
    private final BallService ballService;
    private final Random random = new Random();

    public BallSimulator(MatchRepository matchRepository, BallRepository ballRepository, BallService ballService) {
        this.matchRepository = matchRepository;
        this.ballRepository = ballRepository;
        this.ballService = ballService;
    }

    /**
     * Plays the next ball of a match.
     * Everything runs in ONE transaction with the match row locked, so two calls at the same
     * time (scheduler + admin) can't both decide "this is ball 41".
     */
    @Transactional
    public BallDto playNextBall(String matchId) {
        Match match = lockMatch(matchId);
        List<Ball> gameBalls = ballRepository.findByMatchIdAndGameNoOrderBySeqAsc(matchId, match.getCurrentGameNo());
        GameState state = GameState.next(gameBalls, match.getOversPerInnings());

        if (state.isGameOver()) {
            match.startNextGame();   // game_no + 1; seq keeps going up
            log.info("Match {}: game {} finished, starting game {}", matchId,
                    match.getCurrentGameNo() - 1, match.getCurrentGameNo());
            state = GameState.newGame();
        }

        NewBall ball = randomBall(state);
        // addBall joins this transaction and reads the same (updated) match
        return ballService.addBall(matchId, ball);
    }

    /** Admin "reset": the next ball starts a fresh game. Old balls stay (replay needs them). */
    @Transactional
    public int startNewGame(String matchId) {
        Match match = lockMatch(matchId);
        match.startNextGame();
        return match.getCurrentGameNo();
    }

    private Match lockMatch(String matchId) {
        return matchRepository.findByIdForUpdate(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Match not found"));
    }

    /**
     * Picks what happens on this ball. Out of 100:
     * dot 34, single 30, two 10, three 2, four 10, six 4, wicket 5, wide 3, no-ball 2.
     */
    private NewBall randomBall(GameState state) {
        int roll = random.nextInt(100);   // 0 to 99

        int runs = 0;
        ExtraType extra = null;
        boolean wicket = false;

        if (roll < 34) {
            runs = 0;
        } else if (roll < 64) {
            runs = 1;
        } else if (roll < 74) {
            runs = 2;
        } else if (roll < 76) {
            runs = 3;
        } else if (roll < 86) {
            runs = 4;
        } else if (roll < 90) {
            runs = 6;
        } else if (roll < 95) {
            wicket = true;
        } else if (roll < 98) {
            extra = ExtraType.WD;
            runs = 1;   // a wide gives 1 extra run
        } else {
            extra = ExtraType.NB;
            runs = 1;   // a no-ball gives 1 extra run
        }

        String bowler = Squads.bowler(state.getInnings(), state.getOver());
        return new NewBall(state.getInnings(), state.getOver(), runs, extra, wicket, state.getStriker(), bowler);
    }
}
