package com.example.mockInterview.Configuration;



import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CountVcRabbitMQConfig {
	
	public static final String COUNTVC_QUEUE = "CountVCQueue";
	public static final String COUNTVC_EXCHANGE = "CountVCExchange";
	public static final String COUNTVC_ROUTING_KEY = "CountVCRoutingKey";
	
	@Bean
	public Queue CountVCQueue() {
		return new Queue(COUNTVC_QUEUE);
	}
	
	@Bean
	public DirectExchange CountVCExchange() {
		return new DirectExchange(COUNTVC_EXCHANGE);
	}
	
	@Bean
	public Binding CountVCBinder() {
		return BindingBuilder.bind(CountVCQueue()).to(CountVCExchange()).with(COUNTVC_ROUTING_KEY);
	}
	
}
