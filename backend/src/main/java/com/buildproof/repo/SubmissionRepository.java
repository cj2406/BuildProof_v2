package com.buildproof.repo;

import com.buildproof.domain.Submission;
import com.buildproof.domain.SubmissionStatus;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SubmissionRepository extends JpaRepository<Submission, UUID> {

    interface TrackSolved {
        UUID getTrackId();
        long getSolved();
    }

    interface TaskStats {
        UUID getTaskId();
        long getTotal();
        long getAccepted();
    }

    interface TaskLearners {
        UUID getTaskId();
        long getLearners();
    }

    @EntityGraph(attributePaths = {"task", "task.track", "results"})
    Optional<Submission> findDetailedById(UUID id);

    @EntityGraph(attributePaths = {"task", "task.track"})
    List<Submission> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable page);

    List<Submission> findByUserIdAndTaskIdOrderByCreatedAtDesc(UUID userId, UUID taskId, Pageable page);

    @Query("select distinct s.task.id from Submission s "
            + "where s.user.id = :userId and s.task.track.id = :trackId and s.status = :status")
    List<UUID> findTaskIdsWithStatus(@Param("userId") UUID userId, @Param("trackId") UUID trackId,
                                     @Param("status") SubmissionStatus status);

    /** Tasks the user has submitted to, ignoring grader failures that were not their fault. */
    @Query("select distinct s.task.id from Submission s "
            + "where s.user.id = :userId and s.task.track.id = :trackId and s.status <> :ignored")
    List<UUID> findAttemptedTaskIds(@Param("userId") UUID userId, @Param("trackId") UUID trackId,
                                    @Param("ignored") SubmissionStatus ignored);

    @Query("select s.task.track.id as trackId, count(distinct s.task.id) as solved from Submission s "
            + "where s.user.id = :userId and s.status = :status group by s.task.track.id")
    List<TrackSolved> countSolvedByTrack(@Param("userId") UUID userId, @Param("status") SubmissionStatus status);

    @Query("select s.task.id as taskId, count(s) as total, "
            + "sum(case when s.status = :accepted then 1 else 0 end) as accepted "
            + "from Submission s where s.status not in (:pending) group by s.task.id")
    List<TaskStats> statsByTask(@Param("accepted") SubmissionStatus accepted,
                                @Param("pending") Collection<SubmissionStatus> pending);

    @Query("select s.task.id as taskId, count(distinct s.user.id) as learners "
            + "from Submission s where s.status not in (:pending) group by s.task.id")
    List<TaskLearners> learnersAttemptedByTask(@Param("pending") Collection<SubmissionStatus> pending);

    @Query("select s.task.id as taskId, count(distinct s.user.id) as learners "
            + "from Submission s where s.status = :accepted group by s.task.id")
    List<TaskLearners> learnersSolvedByTask(@Param("accepted") SubmissionStatus accepted);

    @Modifying
    @Query("update Submission s set s.status = :newStatus, s.message = :message, s.updatedAt = :now "
            + "where s.status in (:pending) and s.createdAt < :cutoff")
    int failStale(@Param("newStatus") SubmissionStatus to, @Param("message") String message,
                  @Param("now") Instant now, @Param("cutoff") Instant cutoff,
                  @Param("pending") Collection<SubmissionStatus> pending);
}
