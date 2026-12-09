package com.careerfit.dto.resume;

import com.careerfit.entity.ExperienceLevel;
import com.careerfit.entity.SkillCategory;

import java.util.List;

public record LlmResumeAnalysisResult(
    int overallScore,
    ExperienceLevel experienceLevel,
    String summary,
    List<ExtractedSkillItem> skills,
    List<String> strengths,
    List<String> improvementSuggestions,
    List<String> missingSections
) {
    public record ExtractedSkillItem(String name, SkillCategory category) {
    }
}
