package com.krikbuzz.component;

import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * On/off switch for the automatic simulator. The admin flips it with POST /simulate.
 * AtomicBoolean: safe when the scheduler thread and a web request use it at the same time.
 */
@Component
public class SimulatorControl {

    private final AtomicBoolean running = new AtomicBoolean(true);

    public boolean isRunning() {
        return running.get();
    }

    public void start() {
        running.set(true);
    }

    public void stop() {
        running.set(false);
    }
}
