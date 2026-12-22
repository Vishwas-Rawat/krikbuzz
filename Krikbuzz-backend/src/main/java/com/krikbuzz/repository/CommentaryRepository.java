package com.krikbuzz.repository;

import com.krikbuzz.entity.Commentary;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Talks to the "commentary" table. The AI feature will use this. */
public interface CommentaryRepository extends JpaRepository<Commentary, Long> {

    Optional<Commentary> findByBallId(Long ballId);

    /** Lines for many balls in one query (e.g. the replay list), instead of one query per ball. */
    List<Commentary> findByBallIdIn(Collection<Long> ballIds);
}
