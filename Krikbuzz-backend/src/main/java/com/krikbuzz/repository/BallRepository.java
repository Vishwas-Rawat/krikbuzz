package com.krikbuzz.repository;

import com.krikbuzz.entity.Ball;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** Talks to the "balls" table. Spring writes the SQL from the method names. */
public interface BallRepository extends JpaRepository<Ball, Long> {

    /** Replay: every ball AFTER a seq, oldest first. SQL: WHERE match_id=? AND seq > ? ORDER BY seq */
    List<Ball> findByMatchIdAndSeqGreaterThanOrderBySeqAsc(String matchId, long seq);

    /** All balls of one game (for the scoreboard), oldest first. */
    List<Ball> findByMatchIdAndGameNoOrderBySeqAsc(String matchId, int gameNo);

    /** The balls of one over (to score predictions). */
    List<Ball> findByMatchIdAndGameNoAndInningsAndOverNo(String matchId, int gameNo, int innings, int overNo);

    /** The newest ball of a match (to know the last seq). */
    Optional<Ball> findTopByMatchIdOrderBySeqDesc(String matchId);

    /** One ball by its seq (commentary needs the ball's id). */
    Optional<Ball> findByMatchIdAndSeq(String matchId, long seq);
}
