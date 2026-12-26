package com.krikbuzz.component;

import com.jayway.jsonpath.JsonPath;
import com.krikbuzz.dto.NewBall;
import com.krikbuzz.entity.Match;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.service.BallService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contract tests for WebSocket /ws?matchId=<id>&since=<seq> (rule M3).
 * Starts the real server on a random port and connects like a fan would. No token.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class MatchSocketTest {

    @LocalServerPort
    private int port;

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private BallService ballService;

    /**
     * A test fan: ball messages go into one queue, all other messages (commentary, chat,
     * leaderboard) into another, so the ball checks are not confused by them. Also remembers if it was closed.
     */
    static class TestFan extends TextWebSocketHandler {
        final BlockingQueue<String> messages = new LinkedBlockingQueue<>();
        final BlockingQueue<String> others = new LinkedBlockingQueue<>();
        volatile CloseStatus closed;

        @Override
        protected void handleTextMessage(WebSocketSession session, TextMessage message) {
            String json = message.getPayload();
            if ("ball".equals(JsonPath.read(json, "$.type"))) {
                messages.add(json);
            } else {
                others.add(json);
            }
        }

        @Override
        public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
            closed = status;
        }

        long nextSeq() throws InterruptedException {
            String json = messages.poll(2, TimeUnit.SECONDS);   // must arrive within 2 s
            assertThat(json).as("expected a ball message").isNotNull();
            assertThat((String) JsonPath.read(json, "$.type")).isEqualTo("ball");
            return ((Number) JsonPath.read(json, "$.seq")).longValue();
        }
    }

    private WebSocketSession connect(TestFan fan, String query) throws Exception {
        return new StandardWebSocketClient()
                .execute(fan, "ws://localhost:" + port + "/ws?" + query)
                .get(5, TimeUnit.SECONDS);
    }

    private void bowl(String matchId) {
        ballService.addBall(matchId, new NewBall(1, 1, 1, null, false, "Batter", "Bowler"));
    }

    @Test
    void sendsMissedBallsInOrderThenLiveBalls() throws Exception {
        matchRepository.save(new Match("ws-replay", "Team A", "Team B", 5));
        bowl("ws-replay"); // seq 1
        bowl("ws-replay"); // seq 2
        bowl("ws-replay"); // seq 3

        TestFan fan = new TestFan();
        WebSocketSession session = connect(fan, "matchId=ws-replay&since=1");

        // Missed balls first, in order
        assertThat(fan.nextSeq()).isEqualTo(2);
        assertThat(fan.nextSeq()).isEqualTo(3);

        // Then a live ball
        bowl("ws-replay"); // seq 4
        assertThat(fan.nextSeq()).isEqualTo(4);

        assertThat(fan.messages.poll(300, TimeUnit.MILLISECONDS)).isNull(); // no extra or duplicate balls

        // Rule M6a: the ball's commentary comes AFTER it, as its own "commentary" message
        String line = fan.others.poll(3, TimeUnit.SECONDS);
        assertThat(line).as("expected a commentary message").isNotNull();
        assertThat((String) JsonPath.read(line, "$.type")).isEqualTo("commentary");
        assertThat(((Number) JsonPath.read(line, "$.seq")).longValue()).isEqualTo(4);
        session.close();
    }

    @Test
    void everyFanGetsTheLiveBall() throws Exception {
        matchRepository.save(new Match("ws-fanout", "Team A", "Team B", 5));
        TestFan fan1 = new TestFan();
        TestFan fan2 = new TestFan();
        WebSocketSession s1 = connect(fan1, "matchId=ws-fanout&since=0");
        WebSocketSession s2 = connect(fan2, "matchId=ws-fanout&since=0");

        bowl("ws-fanout"); // seq 1
        assertThat(fan1.nextSeq()).isEqualTo(1);
        assertThat(fan2.nextSeq()).isEqualTo(1);
        s1.close();
        s2.close();
    }

    @Test
    void withoutSinceOnlyLiveBallsAreSent() throws Exception {
        matchRepository.save(new Match("ws-live", "Team A", "Team B", 5));
        bowl("ws-live"); // seq 1, before the fan joins

        TestFan fan = new TestFan();
        WebSocketSession session = connect(fan, "matchId=ws-live");
        assertThat(fan.messages.poll(300, TimeUnit.MILLISECONDS)).isNull(); // old ball not sent

        bowl("ws-live"); // seq 2
        assertThat(fan.nextSeq()).isEqualTo(2);
        session.close();
    }

    @Test
    void sinceBiggerThanTheNewestBallStillGetsLiveBalls() throws Exception {
        matchRepository.save(new Match("ws-big-since", "Team A", "Team B", 5));
        bowl("ws-big-since"); // seq 1

        TestFan fan = new TestFan();
        WebSocketSession session = connect(fan, "matchId=ws-big-since&since=999999");
        assertThat(fan.messages.poll(300, TimeUnit.MILLISECONDS)).isNull(); // nothing to replay

        bowl("ws-big-since"); // seq 2: must still reach the fan
        assertThat(fan.nextSeq()).isEqualTo(2);
        session.close();
    }

    @Test
    void unknownMatchIsClosed() throws Exception {
        TestFan fan = new TestFan();
        connect(fan, "matchId=no-such-match&since=0");
        Thread.sleep(500);
        assertThat(fan.closed).isNotNull();
        assertThat(fan.closed.getCode()).isEqualTo(CloseStatus.POLICY_VIOLATION.getCode());
    }
}
