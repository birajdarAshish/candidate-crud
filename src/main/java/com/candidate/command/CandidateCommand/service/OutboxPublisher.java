package com.candidate.command.CandidateCommand.service;

import com.candidate.command.CandidateCommand.config.RabbitMQConfig;
import com.candidate.command.CandidateCommand.domain.OutboxEvent;
import com.candidate.command.CandidateCommand.domain.OutboxStatus;
import com.candidate.command.CandidateCommand.repository.OutboxEventRepository;
import java.util.List;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class OutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);

    private final OutboxEventRepository outboxEventRepository;
    private final RabbitTemplate rabbitTemplate;

    public OutboxPublisher(
        OutboxEventRepository outboxEventRepository,
        RabbitTemplate rabbitTemplate
    ) {
        this.outboxEventRepository = outboxEventRepository;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Scheduled(fixedDelayString = "${candidate.events.publish-delay-ms:1000}")
    public void publishPendingEvents() {
        for (OutboxEvent event : outboxEventRepository.findTop100ByStatusInOrderByCreatedAtAsc(
            List.of(OutboxStatus.PENDING, OutboxStatus.FAILED)
        )) {
            publish(event);
        }
    }

    @Transactional
    public void publish(OutboxEvent event) {
        try {
            MessageProperties properties = new MessageProperties();
            properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
            properties.setHeader("eventType", event.getEventType());
            properties.setHeader("aggregateType", event.getAggregateType());
            properties.setHeader("aggregateId", event.getAggregateId());
            properties.setHeader("outboxEventId", event.getId().toString());
            properties.setMessageId(event.getId().toString());
            properties.setCorrelationId(event.getId().toString());

            rabbitTemplate.send(
                routingKey(event),
                new Message(event.getPayload().getBytes(java.nio.charset.StandardCharsets.UTF_8), properties)
            );

            event.setStatus(OutboxStatus.PUBLISHED);
            event.setPublishedAt(Instant.now());
            outboxEventRepository.save(event);
        } catch (RuntimeException ex) {
            event.setStatus(OutboxStatus.FAILED);
            outboxEventRepository.save(event);
            log.error("Failed to publish outbox event {}", event.getId(), ex);
        }
    }

    private String routingKey(OutboxEvent event) {
        return switch (event.getEventType()) {
            case "CANDIDATE_CREATED" -> RabbitMQConfig.CANDIDATE_CREATED_ROUTING_KEY;
            case "CANDIDATE_UPDATED" -> "candidate.updated";
            case "CANDIDATE_DELETED" -> "candidate.deleted";
            default -> "candidate." + event.getEventType().toLowerCase().replace('_', '.');
        };
    }
}
