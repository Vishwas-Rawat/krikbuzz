package com.krikbuzz.controller;

import com.krikbuzz.dto.BallsResponse;
import com.krikbuzz.dto.MatchDto;
import com.krikbuzz.dto.MatchesResponse;
import com.krikbuzz.dto.SimulateRequest;
import com.krikbuzz.dto.SimulateResponse;
import com.krikbuzz.service.BallService;
import com.krikbuzz.service.MatchService;
import com.krikbuzz.service.SimulatorService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Watching matches (all GETs are public, see SecurityConfig) and the admin simulator control. */
@RestController
@RequestMapping("/api/matches")
public class MatchController {

    private final MatchService matchService;
    private final BallService ballService;
    private final SimulatorService simulatorService;

    public MatchController(MatchService matchService, BallService ballService, SimulatorService simulatorService) {
        this.matchService = matchService;
        this.ballService = ballService;
        this.simulatorService = simulatorService;
    }

    /** GET /api/matches -> { "matches": [ ... with live score ... ] } */
    @GetMapping
    public MatchesResponse list() {
        return new MatchesResponse(matchService.listMatches());
    }

    /** GET /api/matches/demo -> one match with its score (helper for the frontend) */
    @GetMapping("/{id}")
    public MatchDto get(@PathVariable String id) {
        return matchService.getMatch(id);
    }

    /** Contract: GET /api/matches/:id/balls?since=<seq> -> { "balls": [...] } every ball AFTER seq */
    @GetMapping("/{id}/balls")
    public BallsResponse balls(@PathVariable String id,
                               @RequestParam(defaultValue = "0") long since) {
        return new BallsResponse(ballService.ballsSince(id, since));
    }

    /**
     * Contract: POST /api/matches/:id/simulate -> ADMIN only (a fan gets 403, no token gets 401).
     * Body is optional: {"action": "start" | "stop" | "reset" | "step"}. No body = "step".
     */
    @PostMapping("/{id}/simulate")
    @PreAuthorize("hasRole('ADMIN')")
    public SimulateResponse simulate(@PathVariable String id,
                                     @RequestBody(required = false) SimulateRequest request) {
        String action = null;
        if (request != null) {
            action = request.action();
        }
        return simulatorService.handle(id, action);
    }
}
