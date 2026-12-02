package com.candidate.command.CandidateCommand.repository;

import com.candidate.command.CandidateCommand.domain.OutboxEvent;
import com.candidate.command.CandidateCommand.domain.OutboxStatus;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {

    List<OutboxEvent> findTop100ByStatusInOrderByCreatedAtAsc(Collection<OutboxStatus> statuses);
}
