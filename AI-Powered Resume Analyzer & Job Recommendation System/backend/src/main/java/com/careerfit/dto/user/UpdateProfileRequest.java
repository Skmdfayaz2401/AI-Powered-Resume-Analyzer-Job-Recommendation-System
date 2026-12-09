package com.careerfit.dto.user;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
    @NotBlank(message = "Full name is required")
    @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
    String fullName,

    @Size(max = 200, message = "Headline must not exceed 200 characters")
    String headline,

    @Size(max = 120, message = "Target role must not exceed 120 characters")
    String targetRole,

    @Min(value = 0, message = "Years of experience cannot be negative")
    @Max(value = 60, message = "Years of experience cannot exceed 60")
    Integer yearsOfExperience,

    @Size(max = 120, message = "Location must not exceed 120 characters")
    String location,

    @Size(max = 30, message = "Phone number must not exceed 30 characters")
    String phone
) {
}
