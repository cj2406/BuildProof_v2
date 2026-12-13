package com.buildproof.repo;

import com.buildproof.domain.Track;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrackRepository extends JpaRepository<Track, UUID> {
    List<Track> findAllByOrderByCreatedAtAsc();

    List<Track> findByNameContainingIgnoreCaseOrDescriptionContainingIgnoreCaseOrderByCreatedAtAsc(
            String name, String description);
}
