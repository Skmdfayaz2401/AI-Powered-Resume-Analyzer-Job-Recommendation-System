package com.careerfit.dto.resume;

import com.careerfit.entity.AnalysisStatus;
import com.careerfit.entity.Resume;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

public record ResumeDetailResponse(
    Long id,
    String title,
    String originalFilename,
    Long fileSizeBytes,
    AnalysisStatus analysisStatus,
    Instant uploadedAt,
    String extractedText,
    List<SkillDto> skills,
    ResumeAnalysisDto analysis
) {
    public static ResumeDetailResponse from(Resume resume) {
        List<SkillDto> skillDtos = resume.getSkills().stream()
            .sorted(Comparator.comparing(s -> s.getName().toLowerCase()))
            .map(s -> new SkillDto(s.getId(), s.getName(), s.getCategory()))
            .toList();

        return new ResumeDetailResponse(
            resume.getId(),
            resume.getTitle(),
            resume.getOriginalFilename(),
            resume.getFileSizeBytes(),
            resume.getAnalysisStatus(),
            resume.getUploadedAt(),
            resume.getExtractedText(),
            skillDtos,
            ResumeAnalysisDto.from(resume.getAnalysis())
        );
    }
}
