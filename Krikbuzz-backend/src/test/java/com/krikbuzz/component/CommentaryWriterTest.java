package com.krikbuzz.component;

import com.krikbuzz.dto.NewBall;
import com.krikbuzz.entity.Ball;
import com.krikbuzz.entity.Commentary;
import com.krikbuzz.entity.CommentarySource;
import com.krikbuzz.entity.Match;
import com.krikbuzz.repository.BallRepository;
import com.krikbuzz.repository.CommentaryRepository;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.service.BallService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Rule M6a: every ball gets a commentary line, written on the side.
 * addBall returns at once; the line appears a moment later (AI off in tests → template).
 */
@SpringBootTest
@ActiveProfiles("test")
class CommentaryWriterTest {

    @Autowired
    private BallService ballService;

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private BallRepository ballRepository;

    @Autowired
    private CommentaryRepository commentaryRepository;

    @Test
    void everyBallGetsALineAfterItIsSaved() throws Exception {
        matchRepository.save(new Match("comm-1", "India", "Australia", 5));
        ballService.addBall("comm-1", new NewBall(1, 1, 4, null, false, "Rohit Sharma", "Pat Cummins"));
        Ball ball = ballRepository.findByMatchIdAndSeq("comm-1", 1).orElseThrow();

        // Wait up to 3 s for the commentary thread
        Optional<Commentary> line = Optional.empty();
        for (int i = 0; i < 30 && line.isEmpty(); i++) {
            Thread.sleep(100);
            line = commentaryRepository.findByBallId(ball.getId());
        }

        assertTrue(line.isPresent());
        assertEquals(CommentarySource.FALLBACK, line.get().getSource());
        assertTrue(line.get().getText().contains("Rohit Sharma"));
    }

    @Test
    void aBallTwoBehindIsTooLateForTheAi() {
        assertFalse(CommentaryWriter.tooLate(50, 50)); // the newest ball
        assertFalse(CommentaryWriter.tooLate(51, 50)); // 1 behind: still fine
        assertTrue(CommentaryWriter.tooLate(52, 50));  // 2 behind: template
    }
}
