package com.careerfit.repository;

import com.careerfit.entity.JobMatch;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface JobMatchRepository extends JpaRepository<JobMatch, Long> {

    @EntityGraph(attributePaths = {"job", "job.requiredSkills"})
    List<JobMatch> findByResumeIdAndJobActiveTrueOrderByMatchPercentageDesc(Long resumeId);

    @EntityGraph(attributePaths = {"job", "job.requiredSkills"})
    Optional<JobMatch> findByResumeIdAndJobId(Long resumeId, Long jobId);

    void deleteByJobId(Long jobId);

    void deleteByResumeId(Long resumeId);
}
