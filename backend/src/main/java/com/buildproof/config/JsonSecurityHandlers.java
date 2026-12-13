package com.buildproof.config;

import com.buildproof.web.ApiError;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

/** Writes 401/403 in the same JSON error format as the controllers. */
@Component
public class JsonSecurityHandlers implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper mapper;

    public JsonSecurityHandlers(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void commence(HttpServletRequest req, HttpServletResponse res, AuthenticationException ex)
            throws IOException {
        boolean hadToken = req.getHeader("Authorization") != null;
        write(res, req, HttpStatus.UNAUTHORIZED, hadToken ? "SESSION_EXPIRED" : "UNAUTHENTICATED",
                hadToken ? "Your session has expired. Please sign in again." : "Sign in required");
    }

    @Override
    public void handle(HttpServletRequest req, HttpServletResponse res, AccessDeniedException ex)
            throws IOException {
        write(res, req, HttpStatus.FORBIDDEN, "FORBIDDEN", "You do not have permission to do this");
    }

    private void write(HttpServletResponse res, HttpServletRequest req, HttpStatus status, String code,
                       String message) throws IOException {
        res.setStatus(status.value());
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        mapper.writeValue(res.getWriter(),
                ApiError.of(status.value(), code, message, req.getRequestURI(), null));
    }
}
