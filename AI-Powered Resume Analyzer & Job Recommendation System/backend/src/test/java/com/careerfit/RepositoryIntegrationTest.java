package com.careerfit;

import com.careerfit.entity.*;
import com.careerfit.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class RepositoryIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SkillRepository skillRepository;

    @Autowired
    private ResumeRepository resumeRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private JobMatchRepository jobMatchRepository;

    @Test
    void persistsAndQueriesRelationalEntities() {
        User user = new User();
        user.setFullName("Aarav Sharma");
        user.setEmail("aarav@example.com");
        user.setPasswordHash("hashed");
        user.setRole(Role.USER);
        user = userRepository.save(user);

        Skill javaSkill = skillRepository.save(new Skill("Java", "java", SkillCategory.LANGUAGE));
        Skill springSkill = skillRepository.save(new Skill("Spring Boot", "spring boot", SkillCategory.FRAMEWORK));

        Resume resume = new Resume();
        resume.setUser(user);
        resume.setTitle("Backend Developer Resume");
        resume.setOriginalFilename("resume.pdf");
        resume.setStoragePath("/tmp/resume.pdf");
        resume.setFileSizeBytes(12048L);
        resume.setExtractedText("Java and Spring Boot developer with MySQL experience.");
        resume.setAnalysisStatus(AnalysisStatus.ANALYZED);
        resume.setSkills(Set.of(javaSkill, springSkill));

        ResumeAnalysis analysis = new ResumeAnalysis();
        analysis.setOverallScore(84);
        analysis.setExperienceLevel(ExperienceLevel.MID);
        analysis.setSummary("Strong backend profile.");
        analysis.setStrengths(List.of("Solid Java and Spring Boot background"));
        analysis.setImprovementSuggestions(List.of("Add quantifiable latency metrics"));
        resume.setAnalysis(analysis);

        resume = resumeRepository.save(resume);

        Job job = new Job();
        job.setTitle("Java Backend Engineer");
        job.setCompany("Acme Systems");
        job.setLocation("Bengaluru");
        job.setEmploymentType(EmploymentType.FULL_TIME);
        job.setExperienceLevel(ExperienceLevel.MID);
        job.setMinYearsExperience(2);
        job.setDescription("Build Spring Boot APIs backed by MySQL.");
        job.setCreatedBy(user);
        job.setRequiredSkills(Set.of(javaSkill, springSkill));
        job = jobRepository.save(job);

        JobMatch match = new JobMatch();
        match.setResume(resume);
        match.setJob(job);
        match.setMatchPercentage(92);
        match.setSkillMatchPercentage(100);
        match.setAiFitScore(84);
        match.setMatchedSkills(List.of("Java", "Spring Boot"));
        match.setMissingSkills(List.of());
        match.setRecommendationNote("Strong fit across all required backend skills.");
        jobMatchRepository.save(match);

        assertThat(resumeRepository.findByUserIdOrderByUploadedAtDesc(user.getId())).hasSize(1);
        assertThat(jobMatchRepository.findByResumeIdAndJobActiveTrueOrderByMatchPercentageDesc(resume.getId()))
            .hasSize(1)
            .first()
            .extracting(JobMatch::getMatchPercentage)
            .isEqualTo(92);
    }
}
