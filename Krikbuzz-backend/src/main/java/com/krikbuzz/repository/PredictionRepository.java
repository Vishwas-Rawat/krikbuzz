package com.krikbuzz.repository;

import com.krikbuzz.entity.Prediction;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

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

    /** One fan's total points and guess count in a match (empty if the fan made no guess). */
    @Query("select p.userId as userId, sum(coalesce(p.points, 0)) as totalPoints, count(p) as predictionCount "
            + "from Prediction p where p.matchId = :matchId and p.userId = :userId group by p.userId")
    Optional<LeaderboardRow> totalsFor(@Param("matchId") String matchId, @Param("userId") Long userId);

    /** How many fans have MORE points than this. My rank = this + 1 (same points = same rank). */
    @Query(value = "select count(*) from (select user_id from predictions where match_id = :matchId "
            + "group by user_id having sum(coalesce(points, 0)) > :points) above", nativeQuery = true)
    long countFansAbove(@Param("matchId") String matchId, @Param("points") long points);

    /** One row of the leaderboard query (Spring fills these from the "as" names). */
    interface LeaderboardRow {
        Long getUserId();
        Long getTotalPoints();
        Long getPredictionCount();
    }
}
