package com.candidate.command.CandidateCommand.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String CANDIDATE_CREATED_ROUTING_KEY = "candidate.created";

    @Bean
    CachingConnectionFactory rabbitConnectionFactory(
        @Value("${spring.rabbitmq.host:localhost}") String host,
        @Value("${spring.rabbitmq.port:5672}") int port,
        @Value("${spring.rabbitmq.username:guest}") String username,
        @Value("${spring.rabbitmq.password:guest}") String password
    ) {
        CachingConnectionFactory connectionFactory = new CachingConnectionFactory(host, port);
        connectionFactory.setUsername(username);
        connectionFactory.setPassword(password);
        return connectionFactory;
    }

    @Bean
    RabbitAdmin rabbitAdmin(ConnectionFactory connectionFactory) {
        return new RabbitAdmin(connectionFactory);
    }

    @Bean
    DirectExchange candidateEventsExchange(
        @Value("${candidate.events.exchange:candidate.events}") String exchangeName
    ) {
        return new DirectExchange(exchangeName, true, false);
    }

    @Bean
    Queue candidateDocumentCreationQueue(
        @Value("${candidate.events.document-queue:candidate.document.creation}") String queueName
    ) {
        return new Queue(queueName, true);
    }

    @Bean
    Binding candidateDocumentCreationBinding(
        Queue candidateDocumentCreationQueue,
        DirectExchange candidateEventsExchange
    ) {
        return BindingBuilder.bind(candidateDocumentCreationQueue)
            .to(candidateEventsExchange)
            .with(CANDIDATE_CREATED_ROUTING_KEY);
    }

    @Bean
    RabbitTemplate rabbitTemplate(
        ConnectionFactory connectionFactory,
        DirectExchange candidateEventsExchange
    ) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setExchange(candidateEventsExchange.getName());
        return template;
    }
}
