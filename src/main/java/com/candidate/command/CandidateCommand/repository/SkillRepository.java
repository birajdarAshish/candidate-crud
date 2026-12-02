package com.candidate.command.CandidateCommand.repository;

import com.candidate.command.CandidateCommand.domain.Skill;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SkillRepository extends JpaRepository<Skill, Long> {

    Optional<Skill> findByNameIgnoreCase(String name);
}
