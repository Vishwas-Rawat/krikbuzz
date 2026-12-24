package com.krikbuzz.component;

import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * One connected fan. Remembers the last seq we sent, so the fan never gets a ball twice
 * or out of order.
 *
 * While we are still sending the missed balls ("catching up"), new live balls wait in
 * a small queue. When catch-up is done, the queue is sent, then live balls go straight out.
 * All methods are synchronized: the catch-up and live balls can arrive on different threads.
 */
public class FanConnection {

    private final WebSocketSession session;
    private long lastSentSeq;
    private boolean catchingUp = true;
    private final List<Long> waitingSeqs = new ArrayList<>();
    private final List<TextMessage> waitingMessages = new ArrayList<>();

    public FanConnection(WebSocketSession session, long since) {
        this.session = session;
        this.lastSentSeq = since;
    }

    public WebSocketSession getSession() {
        return session;
    }

    /** Catch-up: send one missed ball (from the database). */
    public synchronized void sendMissed(long seq, TextMessage message) throws IOException {
        sendIfNew(seq, message);
    }

    /** Catch-up is finished: send the live balls that waited, then switch to live mode. */
    public synchronized void finishCatchUp() throws IOException {
        for (int i = 0; i < waitingSeqs.size(); i++) {
            sendIfNew(waitingSeqs.get(i), waitingMessages.get(i));
        }
        waitingSeqs.clear();
        waitingMessages.clear();
        catchingUp = false;
    }

    /** A live ball arrived. Still catching up? Wait in the queue. Otherwise send now. */
    public synchronized void sendLive(long seq, TextMessage message) throws IOException {
        if (catchingUp) {
            waitingSeqs.add(seq);
            waitingMessages.add(message);
            return;
        }
        sendIfNew(seq, message);
    }

    /**
     * A message that is not a ball, e.g. the leaderboard. It has no seq, so no order check.
     * Skipped while catching up: the page loads the leaderboard itself when it opens.
     */
    public synchronized void sendOther(TextMessage message) throws IOException {
        if (catchingUp || !session.isOpen()) {
            return;
        }
        session.sendMessage(message);
    }

    /** Only send balls newer than the last one sent: no duplicates, always in order. */
    private void sendIfNew(long seq, TextMessage message) throws IOException {
        if (seq <= lastSentSeq || !session.isOpen()) {
            return;
        }
        session.sendMessage(message);
        lastSentSeq = seq;
    }
}
