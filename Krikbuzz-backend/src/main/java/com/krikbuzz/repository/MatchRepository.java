package com.krikbuzz.repository;

import com.krikbuzz.entity.Match;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/** Talks to the "matches" table. The id type is String ("demo"). */
public interface MatchRepository extends JpaRepository<Match, String> {

    /**
     * Reads the match AND locks its row until the transaction ends (SELECT ... FOR UPDATE).
     * Used when adding a ball, so two balls can never get the same seq at the same time.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Match m where m.id = :id")
    Optional<Match> findByIdForUpdate(@Param("id") String id);
}
