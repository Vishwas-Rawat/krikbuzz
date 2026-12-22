package com.krikbuzz.repository;

import com.krikbuzz.entity.Ball;
import com.krikbuzz.entity.Commentary;
import com.krikbuzz.entity.CommentarySource;
import com.krikbuzz.entity.Match;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Checks the commentary table: save a line, and the "one line per ball" rule. */
@SpringBootTest
@ActiveProfiles("test")
class CommentaryRepositoryTest {

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private BallRepository ballRepository;

    @Autowired
    private CommentaryRepository commentaryRepository;

    private Ball saveBall(String matchId, long seq) {
        return ballRepository.save(new Ball(matchId, seq, 1, 1, 1, 4, null, false, "Batter", "Bowler"));
    }

    @Test
    void savesAndFindsTheLineForABall() {
        matchRepository.save(new Match("comm-test", "Team A", "Team B", 5));
        Ball ball = saveBall("comm-test", 1);

        commentaryRepository.save(new Commentary(ball.getId(), "FOUR! Driven through covers.", CommentarySource.AI));

        Commentary found = commentaryRepository.findByBallId(ball.getId()).orElseThrow();
        assertThat(found.getText()).isEqualTo("FOUR! Driven through covers.");
        assertThat(found.getSource()).isEqualTo(CommentarySource.AI);
        assertThat(found.getCreatedAt()).isNotNull();
    }

    @Test
    void secondLineForTheSameBallIsRejected() {
        matchRepository.save(new Match("comm-dup", "Team A", "Team B", 5));
        Ball ball = saveBall("comm-dup", 1);
        commentaryRepository.saveAndFlush(new Commentary(ball.getId(), "First line", CommentarySource.AI));

        // The database's UNIQUE (ball_id) rule stops a duplicate, even if code tries twice.
        assertThatThrownBy(() -> commentaryRepository.saveAndFlush(
                new Commentary(ball.getId(), "Second line", CommentarySource.FALLBACK)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
