package com.krikbuzz.controller;

import com.krikbuzz.dto.LeaderboardResponse;
import com.krikbuzz.dto.MyRankResponse;
import com.krikbuzz.dto.PredictionDto;
import com.krikbuzz.dto.PredictionRequest;
import com.krikbuzz.dto.PredictionsResponse;
import com.krikbuzz.exception.ApiException;
import com.krikbuzz.security.AuthUser;
import com.krikbuzz.service.PredictionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Predictions and the leaderboard (rule M4). */
@RestController
@RequestMapping("/api/matches/{id}")
public class PredictionController {

    private final PredictionService predictionService;

    public PredictionController(PredictionService predictionService) {
        this.predictionService = predictionService;
    }

    /** Contract: POST /api/matches/:id/predictions {innings, over, bucket}. Needs a token. */
    @PostMapping("/predictions")
    @ResponseStatus(HttpStatus.CREATED)
    public PredictionDto predict(@PathVariable String id,
                                 @Valid @RequestBody PredictionRequest request,
                                 @AuthenticationPrincipal AuthUser authUser) {
        return predictionService.place(authUser.id(), id, request);
    }

    /**
     * My guesses with their points. GETs under /api/matches are public in SecurityConfig,
     * so we check for the token here.
     */
    @GetMapping("/predictions/me")
    public PredictionsResponse myPredictions(@PathVariable String id, @AuthenticationPrincipal AuthUser authUser) {
        if (authUser == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Log in to see your predictions");
        }
        return new PredictionsResponse(predictionService.myPredictions(authUser.id(), id));
    }

    /** Contract: GET /api/matches/:id/leaderboard. Public. */
    @GetMapping("/leaderboard")
    public LeaderboardResponse leaderboard(@PathVariable String id) {
        return predictionService.leaderboard(id);
    }

    /** My own row on the leaderboard (rank and points), even below the top 20. Needs a token. */
    @GetMapping("/leaderboard/me")
    public MyRankResponse myRank(@PathVariable String id, @AuthenticationPrincipal AuthUser authUser) {
        if (authUser == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Log in to see your rank");
        }
        return new MyRankResponse(predictionService.myRank(authUser.id(), id));
    }
}
