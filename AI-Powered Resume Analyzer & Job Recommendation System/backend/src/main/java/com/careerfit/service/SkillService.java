package com.careerfit.service;

import com.careerfit.entity.Skill;
import com.careerfit.entity.SkillCategory;
import com.careerfit.repository.SkillRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class SkillService {

    private final SkillRepository skillRepository;

    public SkillService(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    @Transactional
    public Set<Skill> resolveSkills(Collection<SkillInput> inputs) {
        if (inputs == null || inputs.isEmpty()) {
            return new LinkedHashSet<>();
        }

        Map<String, SkillInput> uniqueByNormalized = new LinkedHashMap<>();
        for (SkillInput input : inputs) {
            if (input == null || input.name() == null) {
                continue;
            }
            String displayName = input.name().trim().replaceAll("\\s+", " ");
            if (displayName.isEmpty() || displayName.length() > 100) {
                continue;
            }
            String normalized = normalizeSkillName(displayName);
            uniqueByNormalized.putIfAbsent(normalized, new SkillInput(displayName, input.category()));
        }

        if (uniqueByNormalized.isEmpty()) {
            return new LinkedHashSet<>();
        }

        List<Skill> existingSkills = skillRepository.findByNormalizedNameIn(uniqueByNormalized.keySet());
        Map<String, Skill> existingMap = new HashMap<>();
        for (Skill skill : existingSkills) {
            existingMap.put(skill.getNormalizedName(), skill);
        }

        List<Skill> toCreate = new ArrayList<>();
        Set<Skill> resolved = new LinkedHashSet<>();

        for (Map.Entry<String, SkillInput> entry : uniqueByNormalized.entrySet()) {
            Skill existing = existingMap.get(entry.getKey());
            if (existing != null) {
                resolved.add(existing);
            } else {
                Skill created = new Skill(
                    entry.getValue().name(),
                    entry.getKey(),
                    entry.getValue().category() != null ? entry.getValue().category() : SkillCategory.OTHER
                );
                toCreate.add(created);
            }
        }

        if (!toCreate.isEmpty()) {
            resolved.addAll(skillRepository.saveAll(toCreate));
        }

        return resolved;
    }

    @Transactional
    public Set<Skill> resolveSkillNames(Collection<String> names) {
        if (names == null || names.isEmpty()) {
            return new LinkedHashSet<>();
        }
        List<SkillInput> inputs = names.stream()
            .filter(Objects::nonNull)
            .map(name -> new SkillInput(name, SkillCategory.OTHER))
            .toList();
        return resolveSkills(inputs);
    }

    public String normalizeSkillName(String name) {
        String base = name.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        return switch (base) {
            case "reactjs", "react js" -> "react";
            case "react.js" -> "react";
            case "nodejs", "node js" -> "node.js";
            case "springboot" -> "spring boot";
            case "postgres" -> "postgresql";
            case "js" -> "javascript";
            case "ts" -> "typescript";
            default -> base;
        };
    }

    public record SkillInput(String name, SkillCategory category) {
    }
}
