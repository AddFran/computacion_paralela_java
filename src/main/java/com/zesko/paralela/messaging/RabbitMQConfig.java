package com.zesko.paralela.messaging;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String QUEUE_NAME = "tareas.queue";
    public static final String EXCHANGE_NAME = "tareas.exchange";
    public static final String ROUTING_KEY = "tarea.routing";

    public static final String DLQ_NAME = "tareas.dlq";
    public static final String DLQ_EXCHANGE_NAME = "tareas.dlq.exchange";
    public static final String DLQ_ROUTING_KEY = "tarea.dlq";

    public static final String RESULT_EXCHANGE_NAME = "resultados.exchange";
    public static final String RESULT_ROUTING_KEY = "resultados.routing";

    @Value("${app.rabbitmq.result-queue:resultados.queue}")
    private String resultQueueName;

    @Bean
    public Queue taskQueue() {
        return QueueBuilder.durable(QUEUE_NAME)
                .deadLetterExchange(DLQ_EXCHANGE_NAME)
                .deadLetterRoutingKey(DLQ_ROUTING_KEY)
                .build();
    }

    @Bean
    public DirectExchange taskExchange() {
        return new DirectExchange(EXCHANGE_NAME);
    }

    @Bean
    public Binding taskBinding() {
        return BindingBuilder.bind(taskQueue())
                .to(taskExchange())
                .with(ROUTING_KEY);
    }

    @Bean
    public DirectExchange deadLetterExchange() {
        return new DirectExchange(DLQ_EXCHANGE_NAME);
    }

    @Bean
    public Queue deadLetterQueue() {
        return QueueBuilder.durable(DLQ_NAME).build();
    }

    @Bean
    public Binding deadLetterBinding() {
        return BindingBuilder.bind(deadLetterQueue())
                .to(deadLetterExchange())
                .with(DLQ_ROUTING_KEY);
    }

    @Bean
    public JacksonJsonMessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(
            ConnectionFactory connectionFactory,
            JacksonJsonMessageConverter messageConverter) {

        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter);

        return template;
    }

    @Bean
    public Queue resultadosQueue(){
        return QueueBuilder.durable(resultQueueName).build();
    }

    @Bean
    public DirectExchange resultadosExchange() {
        return new DirectExchange(RESULT_EXCHANGE_NAME);
    }

    @Bean
    public Binding resultadosBinding(
            Queue resultadosQueue,
            DirectExchange resultadosExchange) {

        return BindingBuilder
                .bind(resultadosQueue)
                .to(resultadosExchange)
                .with(RESULT_ROUTING_KEY);
    }

}