package com.careerfit.service;

import com.careerfit.config.LlmProperties;
import com.careerfit.dto.match.JobMatchResponse;
import com.careerfit.entity.Job;
import com.careerfit.entity.JobMatch;
import com.careerfit.entity.Resume;
import com.careerfit.entity.Skill;
import com.careerfit.exception.BadRequestException;
import com.careerfit.exception.ExternalServiceException;
import com.careerfit.exception.ResourceNotFoundException;
import com.careerfit.repository.JobMatchRepository;
import com.careerfit.repository.JobRepository;
import com.careerfit.service.LlmClientService.LlmJobMatchEvaluation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.*;

@Service
public class MatchingService {

    private static final Logger log = LoggerFactory.getLogger(MatchingService.class);
    private static final int AI_EVALUATION_TOP_N = 5;

    private final ResumeService resumeService;
    private final JobRepository jobRepository;
    private final JobMatchRepository jobMatchRepository;
    private final LlmClientService llmClientService;
    private final LlmProperties llmProperties;

    public MatchingService(
        ResumeService resumeService,
        JobRepository jobRepository,
        JobMatchRepository jobMatchRepository,
        LlmClientService llmClientService,
        LlmProperties llmProperties
    ) {
        this.resumeService = resumeService;
        this.jobRepository = jobRepository;
        this.jobMatchRepository = jobMatchRepository;
        this.llmClientService = llmClientService;
        this.llmProperties = llmProperties;
    }

    @Transactional
    public List<JobMatchResponse> computeRecommendations(Long userId, Long resumeId) {
        Resume resume = resumeService.findOwnedResume(userId, resumeId);
        List<Job> activeJobs = jobRepository.findByActiveTrueOrderByCreatedAtDesc();
        if (activeJobs.isEmpty()) {
            return List.of();
        }

        Set<String> resumeSkillNorms = extractNormalizedSkillSet(resume);
        List<String> resumeSkillNames = resume.getSkills().stream().map(Skill::getName).sorted().toList();
        String lowerResumeText = resume.getExtractedText() == null ? "" : resume.getExtractedText().toLowerCase(Locale.ROOT);

        List<SkillComparison> comparisons = activeJobs.stream()
            .map(job -> compareSkills(job, resumeSkillNorms, lowerResumeText))
            .sorted(Comparator.comparingInt(SkillComparison::skillMatchPercentage).reversed())
            .toList();

        boolean llmConfigured = StringUtils.hasText(llmProperties.getApiKey());
        List<JobMatch> savedMatches = new ArrayList<>();

        for (int i = 0; i < comparisons.size(); i++) {
            SkillComparison comparison = comparisons.get(i);
            boolean evaluateWithAi = llmConfigured && i < AI_EVALUATION_TOP_N;
            JobMatch match = upsertJobMatch(resume, comparison, resumeSkillNames, evaluateWithAi);
            savedMatches.add(match);
        }

        return savedMatches.stream()
            .sorted(Comparator.comparingInt(JobMatch::getMatchPercentage).reversed())
            .map(JobMatchResponse::from)
            .toList();
    }

    @Transactional
    public JobMatchResponse matchSingleJob(Long userId, Long resumeId, Long jobId) {
        Resume resume = resumeService.findOwnedResume(userId, resumeId);
        Job job = jobRepository.findWithSkillsById(jobId)
            .orElseThrow(() -> new ResourceNotFoundException("Job listing not found"));
        if (!job.isActive()) {
            throw new BadRequestException("Cannot match against an inactive job listing");
        }

        Set<String> resumeSkillNorms = extractNormalizedSkillSet(resume);
        List<String> resumeSkillNames = resume.getSkills().stream().map(Skill::getName).sorted().toList();
        String lowerResumeText = resume.getExtractedText() == null ? "" : resume.getExtractedText().toLowerCase(Locale.ROOT);

        SkillComparison comparison = compareSkills(job, resumeSkillNorms, lowerResumeText);
        boolean llmConfigured = StringUtils.hasText(llmProperties.getApiKey());
        JobMatch match = upsertJobMatch(resume, comparison, resumeSkillNames, llmConfigured);

        return JobMatchResponse.from(match);
    }

    @Transactional(readOnly = true)
    public List<JobMatchResponse> getRecommendations(Long userId, Long resumeId) {
        resumeService.findOwnedResume(userId, resumeId);
        return jobMatchRepository.findByResumeIdAndJobActiveTrueOrderByMatchPercentageDesc(resumeId).stream()
            .map(JobMatchResponse::from)
            .toList();
    }

    private JobMatch upsertJobMatch(
        Resume resume,
        SkillComparison comparison,
        List<String> resumeSkillNames,
        boolean evaluateWithAi
    ) {
        Job job = comparison.job();
        Integer aiFitScore = null;
        String recommendationNote;

        if (evaluateWithAi) {
            try {
                LlmJobMatchEvaluation eval = llmClientService.evaluateJobMatch(
                    resume.getExtractedText(),
                    resumeSkillNames,
                    job,
                    comparison.matchedSkills(),
                    comparison.missingSkills()
                );
                aiFitScore = eval.aiFitScore();
                recommendationNote = eval.recommendationNote();
            } catch (ExternalServiceException ex) {
                log.warn("AI job evaluation fallback for resumeId={} jobId={}: {}", resume.getId(), job.getId(), ex.getMessage());
                recommendationNote = buildDeterministicNote(comparison);
            }
        } else {
            recommendationNote = buildDeterministicNote(comparison);
        }

        int finalPercentage = aiFitScore != null
            ? (int) Math.round(comparison.skillMatchPercentage() * 0.65 + aiFitScore * 0.35)
            : comparison.skillMatchPercentage();

        JobMatch match = jobMatchRepository.findByResumeIdAndJobId(resume.getId(), job.getId())
            .orElseGet(JobMatch::new);
        match.setResume(resume);
        match.setJob(job);
        match.setSkillMatchPercentage(comparison.skillMatchPercentage());
        match.setAiFitScore(aiFitScore);
        match.setMatchPercentage(Math.max(0, Math.min(100, finalPercentage)));
        match.setMatchedSkills(comparison.matchedSkills());
        match.setMissingSkills(comparison.missingSkills());
        match.setRecommendationNote(recommendationNote);

        return jobMatchRepository.save(match);
    }

    private SkillComparison compareSkills(Job job, Set<String> resumeSkillNorms, String lowerResumeText) {
        List<String> matched = new ArrayList<>();
        List<String> missing = new ArrayList<>();

        List<Skill> required = job.getRequiredSkills().stream()
            .sorted(Comparator.comparing(s -> s.getName().toLowerCase(Locale.ROOT)))
            .toList();

        for (Skill skill : required) {
            boolean inExtractedSkills = resumeSkillNorms.contains(skill.getNormalizedName());
            boolean mentionedInText = !lowerResumeText.isEmpty()
                && containsSkillToken(lowerResumeText, skill.getNormalizedName());

            if (inExtractedSkills || mentionedInText) {
                matched.add(skill.getName());
            } else {
                missing.add(skill.getName());
            }
        }

        int skillPercentage = required.isEmpty()
            ? 50
            : (int) Math.round((matched.size() * 100.0) / required.size());

        return new SkillComparison(job, skillPercentage, matched, missing);
    }

    private boolean containsSkillToken(String lowerText, String normalizedSkill) {
        if (normalizedSkill.length() <= 2) {
            return false;
        }
        return lowerText.contains(normalizedSkill);
    }

    private Set<String> extractNormalizedSkillSet(Resume resume) {
        Set<String> set = new HashSet<>();
        for (Skill skill : resume.getSkills()) {
            set.add(skill.getNormalizedName());
        }
        return set;
    }

    private String buildDeterministicNote(SkillComparison comparison) {
        int total = comparison.matchedSkills().size() + comparison.missingSkills().size();
        if (total == 0) {
            return "Job has no structured skill requirements listed yet.";
        }
        if (comparison.missingSkills().isEmpty()) {
            return "Matches all " + total + " required skills for this position.";
        }
        return "Matches " + comparison.matchedSkills().size() + " of " + total
            + " required skills. Missing: " + String.join(", ", comparison.missingSkills()) + ".";
    }

    private record SkillComparison(
        Job job,
        int skillMatchPercentage,
        List<String> matchedSkills,
        List<String> missingSkills
    ) {
    }
}
