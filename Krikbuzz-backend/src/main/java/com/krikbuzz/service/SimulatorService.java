package com.krikbuzz.service;

import com.krikbuzz.component.SimulatorControl;
import com.krikbuzz.dto.BallDto;
import com.krikbuzz.dto.SimulateResponse;
import com.krikbuzz.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** What the admin can do with POST /simulate: start, stop, reset, or play one ball (step). */
@Service
public class SimulatorService {

    private final BallSimulator ballSimulator;
    private final SimulatorControl control;
    private final MatchService matchService;

    public SimulatorService(BallSimulator ballSimulator, SimulatorControl control, MatchService matchService) {
        this.ballSimulator = ballSimulator;
        this.control = control;
        this.matchService = matchService;
    }

    public SimulateResponse handle(String matchId, String action) {
        // No action sent -> play one ball
        if (action == null || action.isBlank()) {
            action = "step";
        }
        action = action.trim().toLowerCase();

        matchService.findMatch(matchId); // 404 if the match doesn't exist

        BallDto ball = null;
        if (action.equals("start")) {
            control.start();
        } else if (action.equals("stop")) {
            control.stop();
        } else if (action.equals("reset")) {
            ballSimulator.startNewGame(matchId);
        } else if (action.equals("step")) {
            ball = ballSimulator.playNextBall(matchId);
        } else {
            throw new ApiException(HttpStatus.BAD_REQUEST, "action must be start, stop, reset or step");
        }

        int gameNo = matchService.findMatch(matchId).getCurrentGameNo();
        return new SimulateResponse(action, control.isRunning(), gameNo, ball);
    }
}
