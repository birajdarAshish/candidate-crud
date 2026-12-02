package com.candidate.command.CandidateCommand.service;

import com.candidate.command.CandidateCommand.domain.Candidate;
import com.candidate.command.CandidateCommand.domain.OutboxEvent;
import com.candidate.command.CandidateCommand.domain.OutboxStatus;
import com.candidate.command.CandidateCommand.domain.Skill;
import com.candidate.command.CandidateCommand.dto.CandidateRequest;
import com.candidate.command.CandidateCommand.dto.CandidateResponse;
import com.candidate.command.CandidateCommand.config.RedisCacheConfig;
import com.candidate.command.CandidateCommand.exception.DuplicateResourceException;
import com.candidate.command.CandidateCommand.exception.ResourceNotFoundException;
import com.candidate.command.CandidateCommand.repository.CandidateRepository;
import com.candidate.command.CandidateCommand.repository.OutboxEventRepository;
import com.candidate.command.CandidateCommand.repository.SkillRepository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CandidateService {

    private static final String AGGREGATE_TYPE = "Candidate";
    private static final String CREATED = "CANDIDATE_CREATED";
    private static final String UPDATED = "CANDIDATE_UPDATED";
    private static final String DELETED = "CANDIDATE_DELETED";

    private final CandidateRepository candidateRepository;
    private final SkillRepository skillRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final JsonMapper jsonMapper;

    public CandidateService(
        CandidateRepository candidateRepository,
        SkillRepository skillRepository,
        OutboxEventRepository outboxEventRepository,
        JsonMapper jsonMapper
    ) {
        this.candidateRepository = candidateRepository;
        this.skillRepository = skillRepository;
        this.outboxEventRepository = outboxEventRepository;
        this.jsonMapper = jsonMapper;
    }

    @CachePut(cacheNames = RedisCacheConfig.CANDIDATES, key = "#result.id")
    public CandidateResponse create(CandidateRequest request) {
        if (candidateRepository.existsByEmailIgnoreCase(request.email())) {
            throw new DuplicateResourceException("Candidate already exists with email " + request.email());
        }

        Candidate candidate = new Candidate(
            UUID.randomUUID(),
            request.fullName(),
            request.email(),
            request.phone(),
            request.location(),
            request.currentTitle(),
            request.currentCompany(),
            request.yearsOfExperience(),
            request.noticePeriodDays(),
            request.expectedSalary(),
            request.currency(),
            request.summary(),
            resolveSkills(request.skills())
        );

        Candidate saved = candidateRepository.save(candidate);
        CandidateResponse response = toResponse(saved);
        recordOutboxEvent(saved.getId(), CREATED, response);
        return response;
    }

    @Cacheable(cacheNames = RedisCacheConfig.CANDIDATES, key = "#id")
    @Transactional(readOnly = true)
    public CandidateResponse getById(UUID id) {
        return toResponse(findRequired(id));
    }

    @Transactional(readOnly = true)
    public List<CandidateResponse> getAll() {
        return candidateRepository.findAllWithSkills().stream()
            .map(this::toResponse)
            .toList();
    }

    @CachePut(cacheNames = RedisCacheConfig.CANDIDATES, key = "#id")
    public CandidateResponse update(UUID id, CandidateRequest request) {
        Candidate candidate = findRequired(id);

        if (candidateRepository.existsByEmailIgnoreCaseAndIdNot(request.email(), id)) {
            throw new DuplicateResourceException("Candidate already exists with email " + request.email());
        }

        candidate.setFullName(request.fullName());
        candidate.setEmail(request.email());
        candidate.setPhone(request.phone());
        candidate.setLocation(request.location());
        candidate.setCurrentTitle(request.currentTitle());
        candidate.setCurrentCompany(request.currentCompany());
        candidate.setYearsOfExperience(request.yearsOfExperience());
        candidate.setNoticePeriodDays(request.noticePeriodDays());
        candidate.setExpectedSalary(request.expectedSalary());
        candidate.setCurrency(request.currency());
        candidate.setSummary(request.summary());
        candidate.setSkills(resolveSkills(request.skills()));

        Candidate saved = candidateRepository.save(candidate);
        CandidateResponse response = toResponse(saved);
        recordOutboxEvent(saved.getId(), UPDATED, response);
        return response;
    }

    @CacheEvict(cacheNames = RedisCacheConfig.CANDIDATES, key = "#id")
    public void delete(UUID id) {
        Candidate candidate = findRequired(id);
        candidateRepository.delete(candidate);
        recordOutboxEvent(id, DELETED, new CandidateDeletedPayload(id));
    }

    private Candidate findRequired(UUID id) {
        return candidateRepository.findByIdWithSkills(id)
            .orElseThrow(() -> new ResourceNotFoundException("Candidate not found: " + id));
    }

    private Set<Skill> resolveSkills(List<String> skillNames) {
        if (skillNames == null || skillNames.isEmpty()) {
            return new LinkedHashSet<>();
        }

        return skillNames.stream()
            .map(String::trim)
            .filter(name -> !name.isEmpty())
            .map(name -> skillRepository.findByNameIgnoreCase(name).orElseGet(() -> skillRepository.save(new Skill(name))))
            .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private void recordOutboxEvent(UUID aggregateId, String eventType, Object payload) {
        try {
            OutboxEvent event = new OutboxEvent(
                UUID.randomUUID(),
                AGGREGATE_TYPE,
                aggregateId.toString(),
                eventType,
                jsonMapper.writeValueAsString(payload),
                OutboxStatus.PENDING
            );
            outboxEventRepository.save(event);
        } catch (JacksonException ex) {
            throw new IllegalStateException("Failed to serialize outbox payload for " + eventType, ex);
        }
    }

    private CandidateResponse toResponse(Candidate candidate) {
        List<String> skills = candidate.getSkills().stream()
            .map(Skill::getName)
            .toList();

        return new CandidateResponse(
            candidate.getId(),
            candidate.getFullName(),
            candidate.getEmail(),
            candidate.getPhone(),
            candidate.getLocation(),
            candidate.getCurrentTitle(),
            candidate.getCurrentCompany(),
            candidate.getYearsOfExperience(),
            candidate.getNoticePeriodDays(),
            candidate.getExpectedSalary(),
            candidate.getCurrency(),
            candidate.getSummary(),
            skills,
            candidate.getCreatedAt(),
            candidate.getUpdatedAt()
        );
    }

    private record CandidateDeletedPayload(UUID id) {
    }
}
