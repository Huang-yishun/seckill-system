package com.seckillmall.config;

import lombok.extern.slf4j.Slf4j;
import org.aopalliance.aop.Advice;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.config.RetryInterceptorBuilder;
import org.springframework.amqp.rabbit.retry.RejectAndDontRequeueRecoverer;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
public class RabbitConfig {
  public static final String ORDER_EXCHANGE = "seckill.order.exchange";
  public static final String ORDER_QUEUE = "seckill.order.queue";
  public static final String ORDER_ROUTING_KEY = "seckill.order.create";
  public static final String ORDER_DLX = "seckill.order.dlx";
  public static final String ORDER_DLQ = "seckill.order.dlq";
  public static final String ORDER_DLK = "seckill.order.dead";

  @Value("${seckill.mq.retry.max-attempts:3}")
  private int retryMaxAttempts;

  @Value("${seckill.mq.retry.initial-interval-ms:200}")
  private long retryInitialIntervalMs;

  @Value("${seckill.mq.retry.multiplier:2.0}")
  private double retryMultiplier;

  @Value("${seckill.mq.retry.max-interval-ms:2000}")
  private long retryMaxIntervalMs;

  @Bean
  public DirectExchange orderExchange() {
    return new DirectExchange(ORDER_EXCHANGE, true, false);
  }

  @Bean
  public Queue orderQueue() {
    return QueueBuilder.durable(ORDER_QUEUE)
      .withArgument("x-dead-letter-exchange", ORDER_DLX)
      .withArgument("x-dead-letter-routing-key", ORDER_DLK)
      .build();
  }

  @Bean
  public DirectExchange orderDlxExchange() {
    return new DirectExchange(ORDER_DLX, true, false);
  }

  @Bean
  public Queue orderDlq() {
    return QueueBuilder.durable(ORDER_DLQ).build();
  }

  @Bean
  public Binding orderBinding(DirectExchange orderExchange, Queue orderQueue) {
    return BindingBuilder.bind(orderQueue).to(orderExchange).with(ORDER_ROUTING_KEY);
  }

  @Bean
  public Binding orderDeadBinding(DirectExchange orderDlxExchange, Queue orderDlq) {
    return BindingBuilder.bind(orderDlq).to(orderDlxExchange).with(ORDER_DLK);
  }

  @Bean
  public Jackson2JsonMessageConverter jackson2JsonMessageConverter() {
    return new Jackson2JsonMessageConverter();
  }

  @Bean
  public RabbitAdmin rabbitAdmin(ConnectionFactory connectionFactory) {
    RabbitAdmin rabbitAdmin = new RabbitAdmin(connectionFactory);
    rabbitAdmin.setAutoStartup(true);
    return rabbitAdmin;
  }

  @Bean
  public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, Jackson2JsonMessageConverter converter) {
    RabbitTemplate template = new RabbitTemplate(connectionFactory);
    template.setMessageConverter(converter);
    template.setMandatory(true);
    template.setConfirmCallback((correlationData, ack, cause) -> {
      if (!ack) {
        String messageId = correlationData == null ? "UNKNOWN" : correlationData.getId();
        log.error("MQ confirm failed, requestId={}, cause={}", messageId, cause);
      }
    });
    template.setReturnsCallback(returned -> {
      String requestId = (String) returned.getMessage().getMessageProperties().getHeaders().get("requestId");
      log.error(
        "MQ return message, requestId={}, exchange={}, routingKey={}, replyCode={}, replyText={}",
        requestId,
        returned.getExchange(),
        returned.getRoutingKey(),
        returned.getReplyCode(),
        returned.getReplyText()
      );
    });
    return template;
  }

  @Bean(name = "orderListenerContainerFactory")
  public SimpleRabbitListenerContainerFactory orderListenerContainerFactory(
    ConnectionFactory connectionFactory,
    Jackson2JsonMessageConverter converter
  ) {
    SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
    factory.setConnectionFactory(connectionFactory);
    factory.setMessageConverter(converter);
    factory.setDefaultRequeueRejected(false);
    factory.setAdviceChain(orderRetryInterceptor());
    return factory;
  }

  @Bean
  public Advice orderRetryInterceptor() {
    return RetryInterceptorBuilder.stateless()
      .maxAttempts(retryMaxAttempts)
      .backOffOptions(retryInitialIntervalMs, retryMultiplier, retryMaxIntervalMs)
      .recoverer(new RejectAndDontRequeueRecoverer())
      .build();
  }
}
