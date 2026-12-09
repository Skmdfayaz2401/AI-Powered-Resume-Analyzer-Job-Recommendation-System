package com.careerfit.repository;

import com.careerfit.entity.Skill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SkillRepository extends JpaRepository<Skill, Long> {

    Optional<Skill> findByNormalizedName(String normalizedName);

    List<Skill> findByNormalizedNameIn(Collection<String> normalizedNames);
}
