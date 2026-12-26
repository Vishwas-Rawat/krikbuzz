package com.krikbuzz.component;

import com.krikbuzz.dto.BallDto;
import com.krikbuzz.entity.Ball;
import com.krikbuzz.repository.BallRepository;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.service.BallService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;
import java.util.Optional;

/**
 * Handles /ws?matchId=demo&since=40
 * 1. Join the hub first, so no live ball is missed while we catch up.
 * 2. Send the missed balls (seq > since) from the database, in order.
 * 3. Send the live balls that arrived meanwhile, then stay live.
 * No "since" in the URL = live balls only (we don't flood a new fan with the whole history).
 */
@Component
public class MatchSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(MatchSocketHandler.class);

    /** A fan that can't take messages for 5 s, or has 512 KB waiting, is dropped (slow client). */
    private static final int SEND_TIME_LIMIT_MS = 5000;
    private static final int BUFFER_LIMIT_BYTES = 512 * 1024;

    private static final String MATCH_ID = "matchId";
    private static final String FAN = "fan";

    private final MatchSocketHub hub;
    private final BallService ballService;
    private final MatchRepository matchRepository;
    private final BallRepository ballRepository;

    public MatchSocketHandler(MatchSocketHub hub, BallService ballService,
                              MatchRepository matchRepository, BallRepository ballRepository) {
        this.hub = hub;
        this.ballService = ballService;
        this.matchRepository = matchRepository;
        this.ballRepository = ballRepository;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession rawSession) throws Exception {
        MultiValueMap<String, String> params = UriComponentsBuilder.fromUri(rawSession.getUri()).build().getQueryParams();
        String matchId = params.getFirst("matchId");
        String sinceText = params.getFirst("since");

        // Check the query: matchId must exist, since must be a number
        if (matchId == null || !matchRepository.existsById(matchId)) {
            rawSession.close(CloseStatus.POLICY_VIOLATION.withReason("Unknown matchId"));
            return;
        }
        // The newest ball we have (0 = no balls yet)
        long latestSeq = 0;
        Optional<Ball> last = ballRepository.findTopByMatchIdOrderBySeqDesc(matchId);
        if (last.isPresent()) {
            latestSeq = last.get().getSeq();
        }

        long since;
        if (sinceText == null || sinceText.isBlank()) {
            // No since: start from the newest ball, so only live balls are sent
            since = latestSeq;
        } else {
            try {
                since = Math.max(0, Long.parseLong(sinceText.trim()));
            } catch (NumberFormatException e) {
                rawSession.close(CloseStatus.BAD_DATA.withReason("since must be a number"));
                return;
            }
            // A since bigger than our newest ball (an old tab after a fresh database, or a typo):
            // start from the newest ball. Otherwise every live ball would look "already sent".
            since = Math.min(since, latestSeq);
        }

        // Thread-safe wrapper: Spring's WebSocketSession must not be written by two threads at once
        WebSocketSession session = new ConcurrentWebSocketSessionDecorator(rawSession, SEND_TIME_LIMIT_MS, BUFFER_LIMIT_BYTES);
        FanConnection fan = new FanConnection(session, since);
        rawSession.getAttributes().put(MATCH_ID, matchId);
        rawSession.getAttributes().put(FAN, fan);

        // 1. Join first: live balls from now on wait in the fan's queue
        hub.join(matchId, fan);

        // 2. Missed balls from the database, oldest first
        List<BallDto> missed = ballService.ballsSince(matchId, since);
        for (BallDto ball : missed) {
            fan.sendMissed(ball.seq(), hub.toMessage(ball));
        }

        // 3. Send what waited, then go live
        fan.finishCatchUp();
        log.debug("Fan joined {} (since {}, sent {} missed balls)", matchId, since, missed.size());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Object matchId = session.getAttributes().get(MATCH_ID);
        Object fan = session.getAttributes().get(FAN);
        if (matchId != null && fan != null) {
            hub.leave((String) matchId, (FanConnection) fan);
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        // e.g. the fan's network dropped. Closing triggers afterConnectionClosed, which removes them.
        if (session.isOpen()) {
            session.close(CloseStatus.SERVER_ERROR);
        }
    }
}
