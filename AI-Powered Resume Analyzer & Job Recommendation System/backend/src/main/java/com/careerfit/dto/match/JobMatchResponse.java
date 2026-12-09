package com.careerfit.dto.match;

import com.careerfit.entity.EmploymentType;
import com.careerfit.entity.ExperienceLevel;
import com.careerfit.entity.Job;
import com.careerfit.entity.JobMatch;

import java.time.Instant;
import java.util.List;

public record JobMatchResponse(
    Long id,
    Long resumeId,
    String resumeTitle,
    Long jobId,
    String jobTitle,
    String company,
    String location,
    EmploymentType employmentType,
    ExperienceLevel experienceLevel,
    String salaryRange,
    Integer matchPercentage,
    Integer skillMatchPercentage,
    Integer aiFitScore,
    List<String> matchedSkills,
    List<String> missingSkills,
    String recommendationNote,
    Instant matchedAt
) {
    public static JobMatchResponse from(JobMatch match) {
        Job job = match.getJob();
        return new JobMatchResponse(
            match.getId(),
            match.getResume().getId(),
            match.getResume().getTitle(),
            job.getId(),
            job.getTitle(),
            job.getCompany(),
            job.getLocation(),
            job.getEmploymentType(),
            job.getExperienceLevel(),
            job.getSalaryRange(),
            match.getMatchPercentage(),
            match.getSkillMatchPercentage(),
            match.getAiFitScore(),
            match.getMatchedSkills(),
            match.getMissingSkills(),
            match.getRecommendationNote(),
            match.getMatchedAt()
        );
    }
}
