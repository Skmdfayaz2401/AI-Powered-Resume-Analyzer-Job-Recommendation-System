package com.careerfit.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
    name = "job_matches",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_job_matches_resume_job", columnNames = {"resume_id", "job_id"})
    },
    indexes = {
        @Index(name = "idx_job_matches_resume_pct", columnList = "resume_id, match_percentage")
    }
)
public class JobMatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resume_id", nullable = false)
    private Resume resume;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id", nullable = false)
    private Job job;

    @Column(name = "match_percentage", nullable = false)
    private Integer matchPercentage;

    @Column(name = "skill_match_percentage", nullable = false)
    private Integer skillMatchPercentage;

    @Column(name = "ai_fit_score")
    private Integer aiFitScore;

    @Convert(converter = StringListConverter.class)
    @Column(name = "matched_skills", columnDefinition = "TEXT")
    private List<String> matchedSkills = new ArrayList<>();

    @Convert(converter = StringListConverter.class)
    @Column(name = "missing_skills", columnDefinition = "TEXT")
    private List<String> missingSkills = new ArrayList<>();

    @Column(name = "recommendation_note", columnDefinition = "TEXT")
    private String recommendationNote;

    @Column(name = "matched_at", nullable = false)
    private Instant matchedAt;

    @PrePersist
    @PreUpdate
    void onMatch() {
        this.matchedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Resume getResume() {
        return resume;
    }

    public void setResume(Resume resume) {
        this.resume = resume;
    }

    public Job getJob() {
        return job;
    }

    public void setJob(Job job) {
        this.job = job;
    }

    public Integer getMatchPercentage() {
        return matchPercentage;
    }

    public void setMatchPercentage(Integer matchPercentage) {
        this.matchPercentage = matchPercentage;
    }

    public Integer getSkillMatchPercentage() {
        return skillMatchPercentage;
    }

    public void setSkillMatchPercentage(Integer skillMatchPercentage) {
        this.skillMatchPercentage = skillMatchPercentage;
    }

    public Integer getAiFitScore() {
        return aiFitScore;
    }

    public void setAiFitScore(Integer aiFitScore) {
        this.aiFitScore = aiFitScore;
    }

    public List<String> getMatchedSkills() {
        return matchedSkills;
    }

    public void setMatchedSkills(List<String> matchedSkills) {
        this.matchedSkills = matchedSkills != null ? matchedSkills : new ArrayList<>();
    }

    public List<String> getMissingSkills() {
        return missingSkills;
    }

    public void setMissingSkills(List<String> missingSkills) {
        this.missingSkills = missingSkills != null ? missingSkills : new ArrayList<>();
    }

    public String getRecommendationNote() {
        return recommendationNote;
    }

    public void setRecommendationNote(String recommendationNote) {
        this.recommendationNote = recommendationNote;
    }

    public Instant getMatchedAt() {
        return matchedAt;
    }
}
