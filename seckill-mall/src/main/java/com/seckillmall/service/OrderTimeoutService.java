package com.seckillmall.service;

import com.seckillmall.domain.OrderStatus;
import com.seckillmall.domain.SeckillOrder;
import com.seckillmall.repository.SeckillOrderRepository;
import com.seckillmall.util.RedisKeys;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderTimeoutService {
  private final SeckillOrderRepository orderRepository;
  private final InventoryService inventoryService;
  private final StringRedisTemplate redisTemplate;

  @Scheduled(fixedDelay = 60000)
  @Transactional
  public void cancelTimeoutOrders() {
    List<SeckillOrder> orders = orderRepository.findByStatusAndPayExpiredAtBefore(OrderStatus.NEW, LocalDateTime.now());
    for (SeckillOrder order : orders) {
      order.setStatus(OrderStatus.CANCELED);
      orderRepository.save(order);
      inventoryService.rollback(order.getActivityId(), order.getSkuId());
      String stockKey = RedisKeys.stockKey(order.getActivityId(), order.getSkuId());
      String userKey = RedisKeys.userKey(order.getActivityId(), order.getSkuId(), order.getUserId());
      redisTemplate.opsForValue().increment(stockKey);
      redisTemplate.delete(userKey);
    }
  }
}
