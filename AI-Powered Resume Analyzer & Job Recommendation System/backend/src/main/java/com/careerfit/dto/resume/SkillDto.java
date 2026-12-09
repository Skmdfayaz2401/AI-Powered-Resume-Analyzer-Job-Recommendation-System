package com.careerfit.dto.resume;

import com.careerfit.entity.SkillCategory;

public record SkillDto(
    Long id,
    String name,
    SkillCategory category
) {
}
