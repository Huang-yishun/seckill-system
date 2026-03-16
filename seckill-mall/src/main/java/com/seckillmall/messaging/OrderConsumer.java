package com.seckillmall.messaging;

import com.seckillmall.config.RabbitConfig;
import com.seckillmall.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OrderConsumer {
  private final OrderService orderService;

  @RabbitListener(queues = RabbitConfig.ORDER_QUEUE, containerFactory = "orderListenerContainerFactory")
  public void handle(SeckillOrderMessage message, @Header(name = "traceId", required = false) String traceId) {
    if (traceId != null && !traceId.isBlank()) {
      MDC.put("traceId", traceId);
    }
    try {
      orderService.createOrder(message);
    } finally {
      MDC.remove("traceId");
    }
  }
}
