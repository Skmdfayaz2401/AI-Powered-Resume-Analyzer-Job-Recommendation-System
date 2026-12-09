package com.careerfit.dto.resume;

import com.careerfit.entity.ExperienceLevel;
import com.careerfit.entity.ResumeAnalysis;

import java.time.Instant;
import java.util.List;

public record ResumeAnalysisDto(
    Long id,
    Integer overallScore,
    ExperienceLevel experienceLevel,
    String summary,
    List<String> strengths,
    List<String> improvementSuggestions,
    List<String> missingSections,
    String llmProvider,
    String llmModel,
    Instant analyzedAt
) {
    public static ResumeAnalysisDto from(ResumeAnalysis analysis) {
        if (analysis == null) {
            return null;
        }
        return new ResumeAnalysisDto(
            analysis.getId(),
            analysis.getOverallScore(),
            analysis.getExperienceLevel(),
            analysis.getSummary(),
            analysis.getStrengths(),
            analysis.getImprovementSuggestions(),
            analysis.getMissingSections(),
            analysis.getLlmProvider(),
            analysis.getLlmModel(),
            analysis.getAnalyzedAt()
        );
    }
}
