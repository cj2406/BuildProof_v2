package com.buildproof.web;

import com.buildproof.config.CurrentUser;
import com.buildproof.dto.ProgressDtos.ProgressResponse;
import com.buildproof.dto.UserDtos.UserDto;
import com.buildproof.service.MeService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me")
public class MeController {

    private final MeService me;

    public MeController(MeService me) {
        this.me = me;
    }

    @GetMapping
    public UserDto me(Authentication auth) {
        return me.me(CurrentUser.id(auth));
    }

    @GetMapping("/progress")
    public ProgressResponse progress(Authentication auth) {
        return me.progress(CurrentUser.id(auth));
    }
}
