package com.careerfit.service;

import com.careerfit.dto.job.JobRequest;
import com.careerfit.dto.job.JobResponse;
import com.careerfit.entity.EmploymentType;
import com.careerfit.entity.ExperienceLevel;
import com.careerfit.entity.Job;
import com.careerfit.entity.User;
import com.careerfit.exception.ResourceNotFoundException;
import com.careerfit.repository.JobMatchRepository;
import com.careerfit.repository.JobRepository;
import com.careerfit.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class JobService {

    private final JobRepository jobRepository;
    private final JobMatchRepository jobMatchRepository;
    private final UserRepository userRepository;
    private final SkillService skillService;

    public JobService(
        JobRepository jobRepository,
        JobMatchRepository jobMatchRepository,
        UserRepository userRepository,
        SkillService skillService
    ) {
        this.jobRepository = jobRepository;
        this.jobMatchRepository = jobMatchRepository;
        this.userRepository = userRepository;
        this.skillService = skillService;
    }

    @Transactional(readOnly = true)
    public List<JobResponse> listJobs(String keyword, ExperienceLevel experienceLevel, EmploymentType employmentType, boolean activeOnly) {
        String search = StringUtils.hasText(keyword) ? keyword.trim() : null;
        return jobRepository.searchJobs(search, activeOnly).stream()
            .filter(job -> experienceLevel == null || job.getExperienceLevel() == experienceLevel)
            .filter(job -> employmentType == null || job.getEmploymentType() == employmentType)
            .map(JobResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public JobResponse getJob(Long jobId, boolean includeInactive) {
        Job job = jobRepository.findWithSkillsById(jobId)
            .orElseThrow(() -> new ResourceNotFoundException("Job listing not found"));
        if (!includeInactive && !job.isActive()) {
            throw new ResourceNotFoundException("Job listing is no longer active");
        }
        return JobResponse.from(job);
    }

    @Transactional
    public JobResponse createJob(Long adminUserId, JobRequest request) {
        User admin = userRepository.findById(adminUserId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Job job = new Job();
        applyJobRequest(job, request);
        job.setCreatedBy(admin);

        return JobResponse.from(jobRepository.save(job));
    }

    @Transactional
    public JobResponse updateJob(Long jobId, JobRequest request) {
        Job job = jobRepository.findWithSkillsById(jobId)
            .orElseThrow(() -> new ResourceNotFoundException("Job listing not found"));

        applyJobRequest(job, request);
        return JobResponse.from(jobRepository.save(job));
    }

    @Transactional
    public JobResponse setJobActive(Long jobId, boolean active) {
        Job job = jobRepository.findWithSkillsById(jobId)
            .orElseThrow(() -> new ResourceNotFoundException("Job listing not found"));
        job.setActive(active);
        return JobResponse.from(jobRepository.save(job));
    }

    @Transactional
    public void deleteJob(Long jobId) {
        Job job = jobRepository.findById(jobId)
            .orElseThrow(() -> new ResourceNotFoundException("Job listing not found"));
        jobMatchRepository.deleteByJobId(job.getId());
        jobRepository.delete(job);
    }

    private void applyJobRequest(Job job, JobRequest request) {
        job.setTitle(request.title().trim());
        job.setCompany(request.company().trim());
        job.setLocation(request.location().trim());
        job.setEmploymentType(request.employmentType());
        job.setExperienceLevel(request.experienceLevel());
        job.setMinYearsExperience(request.minYearsExperience());
        job.setSalaryRange(StringUtils.hasText(request.salaryRange()) ? request.salaryRange().trim() : null);
        job.setDescription(request.description().trim());
        job.setActive(request.active() == null || request.active());
        job.setRequiredSkills(skillService.resolveSkillNames(request.requiredSkills()));
    }
}
