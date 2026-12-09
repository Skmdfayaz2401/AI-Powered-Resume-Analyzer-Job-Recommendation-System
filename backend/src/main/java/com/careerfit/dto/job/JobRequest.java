package com.careerfit.dto.job;

import com.careerfit.entity.EmploymentType;
import com.careerfit.entity.ExperienceLevel;
import jakarta.validation.constraints.*;

import java.util.List;

public record JobRequest(
    @NotBlank(message = "Job title is required")
    @Size(max = 160, message = "Job title must not exceed 160 characters")
    String title,

    @NotBlank(message = "Company name is required")
    @Size(max = 140, message = "Company name must not exceed 140 characters")
    String company,

    @NotBlank(message = "Location is required")
    @Size(max = 140, message = "Location must not exceed 140 characters")
    String location,

    @NotNull(message = "Employment type is required")
    EmploymentType employmentType,

    @NotNull(message = "Experience level is required")
    ExperienceLevel experienceLevel,

    @NotNull(message = "Minimum years of experience is required")
    @Min(value = 0, message = "Minimum years cannot be negative")
    @Max(value = 40, message = "Minimum years cannot exceed 40")
    Integer minYearsExperience,

    @Size(max = 100, message = "Salary range must not exceed 100 characters")
    String salaryRange,

    @NotBlank(message = "Job description is required")
    @Size(min = 20, max = 10000, message = "Job description must be between 20 and 10000 characters")
    String description,

    Boolean active,

    @NotEmpty(message = "Please specify at least one required skill")
    List<@NotBlank(message = "Skill name cannot be blank") String> requiredSkills
) {
}
