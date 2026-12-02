package com.candidate.command.CandidateCommand.repository;

import com.candidate.command.CandidateCommand.domain.Candidate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CandidateRepository extends JpaRepository<Candidate, UUID> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, UUID id);

    @Query("SELECT DISTINCT c FROM Candidate c LEFT JOIN FETCH c.skills WHERE c.id = :id")
    Optional<Candidate> findByIdWithSkills(@Param("id") UUID id);

    @Query("SELECT DISTINCT c FROM Candidate c LEFT JOIN FETCH c.skills")
    List<Candidate> findAllWithSkills();
}
