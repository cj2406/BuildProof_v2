package com.buildproof.service;

import com.buildproof.domain.Submission;
import com.buildproof.dto.SubmissionDtos.SubmissionDto;
import com.buildproof.dto.SubmissionDtos.TestResultDto;
import java.util.List;

/** Call only inside a transaction: it touches lazy task/track/results. */
final class SubmissionMapper {
    private SubmissionMapper() {}

    static SubmissionDto toDto(Submission s, boolean detail) {
        List<TestResultDto> results = detail
                ? s.getResults().stream().map(r -> new TestResultDto(
                        r.getPosition(), r.isHidden(), r.getStatus(), r.isPassed(),
                        r.getInput(), r.getExpectedOutput(), r.getActualOutput(), r.getStderr(),
                        r.getTimeMs(), r.getMemoryKb())).toList()
                : null;
        return new SubmissionDto(
                s.getId(), s.getTask().getId(), s.getTask().getTitle(),
                s.getTask().getTrack().getId(), s.getTask().getTrack().getName(),
                s.getLanguage().getId(), s.getStatus(), s.getMessage(),
                s.getPassedCount(), s.getTotalCount(), s.getTimeMs(), s.getMemoryKb(), s.getCreatedAt(),
                detail ? s.getSourceCode() : null, results);
    }
}
