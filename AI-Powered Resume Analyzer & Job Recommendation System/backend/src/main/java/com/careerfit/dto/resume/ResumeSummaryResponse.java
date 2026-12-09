package com.careerfit.dto.resume;

import com.careerfit.entity.AnalysisStatus;
import com.careerfit.entity.Resume;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

public record ResumeSummaryResponse(
    Long id,
    String title,
    String originalFilename,
    Long fileSizeBytes,
    AnalysisStatus analysisStatus,
    Instant uploadedAt,
    Integer overallScore,
    String experienceLevel,
    int skillCount,
    List<SkillDto> skills
) {
    public static ResumeSummaryResponse from(Resume resume) {
        List<SkillDto> skillDtos = resume.getSkills().stream()
            .sorted(Comparator.comparing(s -> s.getName().toLowerCase()))
            .map(s -> new SkillDto(s.getId(), s.getName(), s.getCategory()))
            .toList();

        return new ResumeSummaryResponse(
            resume.getId(),
            resume.getTitle(),
            resume.getOriginalFilename(),
            resume.getFileSizeBytes(),
            resume.getAnalysisStatus(),
            resume.getUploadedAt(),
            resume.getAnalysis() != null ? resume.getAnalysis().getOverallScore() : null,
            resume.getAnalysis() != null ? resume.getAnalysis().getExperienceLevel().name() : null,
            skillDtos.size(),
            skillDtos
        );
    }
}
