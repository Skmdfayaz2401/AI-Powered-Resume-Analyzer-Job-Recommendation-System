package com.careerfit.dto.job;

import com.careerfit.dto.resume.SkillDto;
import com.careerfit.entity.EmploymentType;
import com.careerfit.entity.ExperienceLevel;
import com.careerfit.entity.Job;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

public record JobResponse(
    Long id,
    String title,
    String company,
    String location,
    EmploymentType employmentType,
    ExperienceLevel experienceLevel,
    Integer minYearsExperience,
    String salaryRange,
    String description,
    boolean active,
    List<SkillDto> requiredSkills,
    Instant createdAt,
    Instant updatedAt
) {
    public static JobResponse from(Job job) {
        List<SkillDto> skills = job.getRequiredSkills().stream()
            .sorted(Comparator.comparing(s -> s.getName().toLowerCase()))
            .map(s -> new SkillDto(s.getId(), s.getName(), s.getCategory()))
            .toList();

        return new JobResponse(
            job.getId(),
            job.getTitle(),
            job.getCompany(),
            job.getLocation(),
            job.getEmploymentType(),
            job.getExperienceLevel(),
            job.getMinYearsExperience(),
            job.getSalaryRange(),
            job.getDescription(),
            job.isActive(),
            skills,
            job.getCreatedAt(),
            job.getUpdatedAt()
        );
    }
}
