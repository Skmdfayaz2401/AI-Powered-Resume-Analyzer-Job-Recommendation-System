package com.careerfit.dto.auth;

import com.careerfit.dto.user.UserProfileResponse;

public record AuthResponse(
    String accessToken,
    String tokenType,
    long expiresInMs,
    UserProfileResponse user
) {
}
