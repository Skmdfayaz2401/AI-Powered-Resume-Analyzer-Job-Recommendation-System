package com.careerfit.dto.admin;

import com.careerfit.dto.job.JobResponse;
import com.careerfit.dto.user.UserProfileResponse;

import java.util.List;

public record AdminOverviewResponse(
    long totalUsers,
    long activeUsers,
    long totalResumes,
    long analyzedResumes,
    long totalJobs,
    long activeJobs,
    long totalSkills,
    List<UserProfileResponse> users,
    List<JobResponse> jobs
) {
}
