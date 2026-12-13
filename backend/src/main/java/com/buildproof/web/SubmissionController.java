package com.buildproof.web;

import com.buildproof.config.CurrentUser;
import com.buildproof.dto.SubmissionDtos.SubmissionDto;
import com.buildproof.service.SubmissionService;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/submissions")
public class SubmissionController {

    private final SubmissionService submissions;

    public SubmissionController(SubmissionService submissions) {
        this.submissions = submissions;
    }

    /** Poll this until status is no longer QUEUED or PROCESSING. Only the owner can read a submission. */
    @GetMapping("/{id}")
    public SubmissionDto get(@PathVariable UUID id, Authentication auth) {
        return submissions.get(CurrentUser.id(auth), id);
    }
}
