package com.krikbuzz.component;

import com.krikbuzz.service.BallSimulator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Plays a ball in the "demo" match every few seconds, forever (contract: at least 1 ball / 3 s).
 * Turned off in tests with app.simulator.enabled=false, so tests control every ball.
 */
@Component
@ConditionalOnProperty(name = "app.simulator.enabled", havingValue = "true", matchIfMissing = true)
public class SimulatorScheduler {

    private static final Logger log = LoggerFactory.getLogger(SimulatorScheduler.class);
    static final String DEMO_MATCH_ID = "demo";

    private final BallSimulator ballSimulator;
    private final SimulatorControl control;

    public SimulatorScheduler(BallSimulator ballSimulator, SimulatorControl control) {
        this.ballSimulator = ballSimulator;
        this.control = control;
    }

    /** fixedDelay: wait this long AFTER the last ball finished saving, then play the next. */
    @Scheduled(fixedDelayString = "${app.simulator.interval-ms:2500}",
               initialDelayString = "${app.simulator.initial-delay-ms:3000}")
    public void tick() {
        if (!control.isRunning()) {
            return;   // admin pressed stop
        }
        try {
            ballSimulator.playNextBall(DEMO_MATCH_ID);
        } catch (Exception e) {
            // Never let one bad ball kill the scheduler: log it and try again next tick
            log.warn("Simulator could not play a ball: {}", e.getMessage());
        }
    }
}
