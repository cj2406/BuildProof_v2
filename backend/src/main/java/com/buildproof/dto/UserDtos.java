package com.buildproof.dto;

import com.buildproof.domain.AppUser;
import com.buildproof.domain.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public final class UserDtos {
    private UserDtos() {}

    public record UserDto(UUID id, String email, String name, String pictureUrl, Role role) {
        public static UserDto of(AppUser u) {
            return new UserDto(u.getId(), u.getEmail(), u.getName(), u.getPictureUrl(), u.getRole());
        }
    }

    public record GoogleSignInRequest(@NotBlank @Size(max = 4000) String idToken) {}

    public record DevLoginRequest(@NotBlank @Email @Size(max = 90) String email, @Size(max = 200) String name) {}

    public record AuthResponse(String accessToken, String tokenType, long expiresIn, UserDto user) {}

    public record RoleRequest(@NotNull Role role) {}
}
