package com.seckillmall.service;

import com.seckillmall.domain.OrderStatus;
import com.seckillmall.domain.RequestStatus;
import com.seckillmall.domain.SeckillOrder;
import com.seckillmall.domain.SeckillOrderRequest;
import com.seckillmall.dto.OrderView;
import com.seckillmall.messaging.SeckillOrderMessage;
import com.seckillmall.repository.SeckillOrderRepository;
import com.seckillmall.repository.SeckillOrderRequestRepository;
import com.seckillmall.util.RedisKeys;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderService {
  private final SeckillOrderRepository orderRepository;
  private final SeckillOrderRequestRepository requestRepository;
  private final InventoryService inventoryService;
  private final StringRedisTemplate redisTemplate;

  @Value("${seckill.order.pay-timeout-minutes:15}")
  private long payTimeoutMinutes;

  @Transactional
  public void createOrder(SeckillOrderMessage message) {
    Optional<SeckillOrder> exists = orderRepository.findByRequestId(message.requestId());
    if (exists.isPresent()) {
      return;
    }
    SeckillOrderRequest request = requestRepository.findByRequestId(message.requestId())
      .orElseGet(() -> {
        SeckillOrderRequest r = new SeckillOrderRequest();
        r.setRequestId(message.requestId());
        r.setUserId(message.userId());
        r.setActivityId(message.activityId());
        r.setSkuId(message.skuId());
        r.setStatus(RequestStatus.NEW);
        r.setCreatedAt(LocalDateTime.now());
        return requestRepository.save(r);
      });

    try {
      inventoryService.deduct(message.activityId(), message.skuId());
      SeckillOrder order = new SeckillOrder();
      order.setOrderNo(UUID.randomUUID().toString().replace("-", ""));
      order.setRequestId(message.requestId());
      order.setUserId(message.userId());
      order.setActivityId(message.activityId());
      order.setSkuId(message.skuId());
      order.setStatus(OrderStatus.NEW);
      order.setCreatedAt(LocalDateTime.now());
      order.setPayExpiredAt(LocalDateTime.now().plusMinutes(payTimeoutMinutes));
      orderRepository.save(order);

      request.setStatus(RequestStatus.SUCCESS);
      requestRepository.save(request);
    } catch (RuntimeException ex) {
      request.setStatus(RequestStatus.FAILED);
      requestRepository.save(request);
      compensate(message.activityId(), message.skuId(), message.userId());
      throw ex;
    }
  }

  public Optional<OrderView> findOrderView(String requestId) {
    return orderRepository.findByRequestId(requestId)
      .map(order -> new OrderView(order.getRequestId(), order.getOrderNo(), order.getStatus()));
  }

  public void compensate(Long activityId, Long skuId, Long userId) {
    String stockKey = RedisKeys.stockKey(activityId, skuId);
    String userKey = RedisKeys.userKey(activityId, skuId, userId);
    redisTemplate.opsForValue().increment(stockKey);
    redisTemplate.delete(userKey);
  }
}
