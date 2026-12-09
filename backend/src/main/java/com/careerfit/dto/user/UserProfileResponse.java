package com.careerfit.dto.user;

import com.careerfit.entity.Role;
import com.careerfit.entity.User;

import java.time.Instant;

public record UserProfileResponse(
    Long id,
    String fullName,
    String email,
    Role role,
    String headline,
    String targetRole,
    Integer yearsOfExperience,
    String location,
    String phone,
    boolean active,
    Instant createdAt
) {
    public static UserProfileResponse from(User user) {
        return new UserProfileResponse(
            user.getId(),
            user.getFullName(),
            user.getEmail(),
            user.getRole(),
            user.getHeadline(),
            user.getTargetRole(),
            user.getYearsOfExperience(),
            user.getLocation(),
            user.getPhone(),
            user.isActive(),
            user.getCreatedAt()
        );
    }
}
