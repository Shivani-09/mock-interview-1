package com.example.mockInterview;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class RabbitMQConfig {

    // Main processing exchange and queue
    public static final String FILE_PROCESSING_EXCHANGE = "fileProcessingExchange";
    public static final String FILE_PROCESSING_REQUEST_QUEUE = "fileProcessingRequestQueue";
    public static final String FILE_PROCESSING_ROUTING_KEY = "fileProcess";

    // Dead-letter queue and exchange (for failed messages)
    public static final String DEAD_LETTER_EXCHANGE = "deadLetterExchange";
    public static final String DEAD_LETTER_QUEUE = "deadLetterQueue";
    public static final String DEAD_LETTER_ROUTING_KEY = "deadLetter";

    // Primary Queue for file processing requests
    @Bean
    public Queue fileProcessingRequestQueue() {
        Map<String, Object> args = new HashMap<>();
        args.put("x-dead-letter-exchange", DEAD_LETTER_EXCHANGE);
        args.put("x-dead-letter-routing-key", DEAD_LETTER_ROUTING_KEY);
        return new Queue(FILE_PROCESSING_REQUEST_QUEUE, false, false, false, args);
    }
    
    // Main exchange for file processing
    @Bean
    public DirectExchange fileProcessingExchange() {
        return new DirectExchange(FILE_PROCESSING_EXCHANGE);
    }
    
    // Binding the main queue to the main exchange with a routing key
    @Bean
    public Binding fileProcessingBinding() {
        return BindingBuilder.bind(fileProcessingRequestQueue()).to(fileProcessingExchange()).with(FILE_PROCESSING_ROUTING_KEY);
    }

    // Dead-letter queue and exchange configuration
    @Bean
    public DirectExchange deadLetterExchange() {
        return new DirectExchange(DEAD_LETTER_EXCHANGE);
    }

    @Bean
    public Queue deadLetterQueue() {
        return new Queue(DEAD_LETTER_QUEUE, false);
    }

    @Bean
    public Binding deadLetterBinding() {
        return BindingBuilder.bind(deadLetterQueue()).to(deadLetterExchange()).with(DEAD_LETTER_ROUTING_KEY);
    }

    // Message converter and template
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate rabbitTemplate = new RabbitTemplate(connectionFactory);
        rabbitTemplate.setMessageConverter(jsonMessageConverter());
        return rabbitTemplate;
    }
}
