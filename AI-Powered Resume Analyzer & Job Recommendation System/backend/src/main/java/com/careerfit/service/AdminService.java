package com.careerfit.service;

import com.careerfit.dto.admin.AdminOverviewResponse;
import com.careerfit.dto.admin.AdminUserUpdateRequest;
import com.careerfit.dto.job.JobResponse;
import com.careerfit.dto.user.UserProfileResponse;
import com.careerfit.entity.AnalysisStatus;
import com.careerfit.entity.User;
import com.careerfit.exception.BadRequestException;
import com.careerfit.exception.ResourceNotFoundException;
import com.careerfit.repository.JobRepository;
import com.careerfit.repository.ResumeRepository;
import com.careerfit.repository.SkillRepository;
import com.careerfit.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final ResumeRepository resumeRepository;
    private final JobRepository jobRepository;
    private final SkillRepository skillRepository;

    public AdminService(
        UserRepository userRepository,
        ResumeRepository resumeRepository,
        JobRepository jobRepository,
        SkillRepository skillRepository
    ) {
        this.userRepository = userRepository;
        this.resumeRepository = resumeRepository;
        this.jobRepository = jobRepository;
        this.skillRepository = skillRepository;
    }

    @Transactional(readOnly = true)
    public AdminOverviewResponse getOverview() {
        List<UserProfileResponse> users = userRepository
            .findAll(Sort.by(Sort.Direction.DESC, "createdAt"))
            .stream()
            .map(UserProfileResponse::from)
            .toList();

        List<JobResponse> jobs = jobRepository.findAllByOrderByCreatedAtDesc().stream()
            .map(JobResponse::from)
            .toList();

        return new AdminOverviewResponse(
            userRepository.count(),
            userRepository.countByActiveTrue(),
            resumeRepository.count(),
            resumeRepository.countByAnalysisStatus(AnalysisStatus.ANALYZED),
            jobRepository.count(),
            jobRepository.countByActiveTrue(),
            skillRepository.count(),
            users,
            jobs
        );
    }

    @Transactional
    public UserProfileResponse updateUser(Long currentAdminId, Long targetUserId, AdminUserUpdateRequest request) {
        if (currentAdminId.equals(targetUserId)) {
            throw new BadRequestException("You cannot modify your own admin role or active status");
        }
        User target = userRepository.findById(targetUserId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        target.setRole(request.role());
        target.setActive(request.active());

        return UserProfileResponse.from(userRepository.save(target));
    }
}
