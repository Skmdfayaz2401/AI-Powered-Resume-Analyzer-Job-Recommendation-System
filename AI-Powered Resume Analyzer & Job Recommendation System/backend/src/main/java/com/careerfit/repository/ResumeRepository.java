package com.careerfit.repository;

import com.careerfit.entity.AnalysisStatus;
import com.careerfit.entity.Resume;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ResumeRepository extends JpaRepository<Resume, Long> {

    @EntityGraph(attributePaths = {"skills", "analysis"})
    List<Resume> findByUserIdOrderByUploadedAtDesc(Long userId);

    @EntityGraph(attributePaths = {"skills", "analysis", "user"})
    Optional<Resume> findByIdAndUserId(Long id, Long userId);

    @EntityGraph(attributePaths = {"skills", "analysis", "user"})
    Optional<Resume> findWithDetailsById(Long id);

    long countByUserId(Long userId);

    long countByAnalysisStatus(AnalysisStatus status);
}
