package com.careerfit.repository;

import com.careerfit.entity.Job;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface JobRepository extends JpaRepository<Job, Long> {

    @EntityGraph(attributePaths = {"requiredSkills"})
    List<Job> findByActiveTrueOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"requiredSkills"})
    List<Job> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"requiredSkills"})
    Optional<Job> findWithSkillsById(Long id);

    @EntityGraph(attributePaths = {"requiredSkills"})
    @Query("""
        SELECT DISTINCT j FROM Job j
        WHERE (:activeOnly = false OR j.active = true)
          AND (:keyword IS NULL OR LOWER(j.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
               OR LOWER(j.company) LIKE LOWER(CONCAT('%', :keyword, '%'))
               OR LOWER(j.location) LIKE LOWER(CONCAT('%', :keyword, '%')))
        ORDER BY j.createdAt DESC
        """)
    List<Job> searchJobs(@Param("keyword") String keyword, @Param("activeOnly") boolean activeOnly);

    long countByActiveTrue();
}
