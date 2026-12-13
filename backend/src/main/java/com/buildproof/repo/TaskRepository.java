package com.buildproof.repo;

import com.buildproof.domain.Task;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TaskRepository extends JpaRepository<Task, UUID> {

    interface TrackCount {
        UUID getTrackId();
        long getTotal();
    }

    @EntityGraph(attributePaths = {"track"})
    Optional<Task> findWithTrackById(UUID id);

    List<Task> findByTrackIdOrderByPositionAsc(UUID trackId);

    @Query("select coalesce(max(t.position), 0) from Task t where t.track.id = :trackId")
    int findMaxPosition(@Param("trackId") UUID trackId);

    @Query("select t.track.id as trackId, count(t) as total from Task t group by t.track.id")
    List<TrackCount> countTasksByTrack();

    @EntityGraph(attributePaths = {"track"})
    @Query("select t from Task t order by t.track.createdAt asc, t.position asc")
    List<Task> findAllWithTrackOrdered();
}
