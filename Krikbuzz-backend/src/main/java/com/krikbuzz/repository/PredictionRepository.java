package com.krikbuzz.repository;

import com.krikbuzz.entity.Prediction;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/** Talks to the "predictions" table. */
public interface PredictionRepository extends JpaRepository<Prediction, Long> {

    /** Did this fan already guess this over? */
    boolean existsByUserIdAndMatchIdAndGameNoAndInningsAndOverNo(
            Long userId, String matchId, int gameNo, int innings, int overNo);

    /** Guesses of one over that are not scored yet. */
    List<Prediction> findByMatchIdAndGameNoAndInningsAndOverNoAndPointsIsNull(
            String matchId, int gameNo, int innings, int overNo);

    /** Not-scored guesses of one innings (for overs that were never bowled). */
    List<Prediction> findByMatchIdAndGameNoAndInningsAndPointsIsNull(String matchId, int gameNo, int innings);

    /** Not-scored guesses of one game (for overs that were never bowled). */
    List<Prediction> findByMatchIdAndGameNoAndPointsIsNull(String matchId, int gameNo);

    /** A fan's newest 20 guesses in a match. */
    List<Prediction> findTop20ByUserIdAndMatchIdOrderByIdDesc(Long userId, String matchId);

    /**
     * Leaderboard: total points per fan, highest first.
     * SQL: SELECT user_id, SUM(points), COUNT(*) ... GROUP BY user_id ORDER BY SUM(points) DESC
     */
    @Query("select p.userId as userId, sum(coalesce(p.points, 0)) as totalPoints, count(p) as predictionCount "
            + "from Prediction p where p.matchId = :matchId group by p.userId "
            + "order by sum(coalesce(p.points, 0)) desc, count(p) desc, p.userId asc")
    List<LeaderboardRow> leaderboard(@Param("matchId") String matchId, Pageable page);

    /** One row of the leaderboard query (Spring fills these from the "as" names). */
    interface LeaderboardRow {
        Long getUserId();
        Long getTotalPoints();
        Long getPredictionCount();
    }
}
