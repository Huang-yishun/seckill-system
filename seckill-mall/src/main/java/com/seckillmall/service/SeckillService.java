package com.seckillmall.service;

import com.seckillmall.config.RabbitConfig;
import com.seckillmall.controller.BizException;
import com.seckillmall.domain.Activity;
import com.seckillmall.domain.ActivityStatus;
import com.seckillmall.domain.RequestStatus;
import com.seckillmall.domain.SeckillOrderRequest;
import com.seckillmall.messaging.SeckillOrderMessage;
import com.seckillmall.repository.ActivityRepository;
import com.seckillmall.repository.SeckillOrderRequestRepository;
import com.seckillmall.util.RedisKeys;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Slf4j
@Service
@RequiredArgsConstructor
public class SeckillService {
  private final ActivityRepository activityRepository;
  private final SeckillOrderRequestRepository requestRepository;
  private final StringRedisTemplate redisTemplate;
  private final RedisScript<Long> seckillScript;
  private final RabbitTemplate rabbitTemplate;
  private final RateLimitService rateLimitService;

  @Value("${seckill.redis.user-key-ttl-seconds:7200}")
  private long userKeyTtlSeconds;

  @Transactional
  public String requestSeckill(Long userId, Long activityId, Long skuId) {
    Activity activity = activityRepository.findById(activityId).orElseThrow();
    LocalDateTime now = LocalDateTime.now();
    if (activity.getStatus() != ActivityStatus.RUNNING) {
      throw new IllegalStateException("活动未开始或已结束");
    }
    if (activity.getStartTime() != null && now.isBefore(activity.getStartTime())) {
      throw new IllegalStateException("活动未开始");
    }
    if (activity.getEndTime() != null && now.isAfter(activity.getEndTime())) {
      throw new IllegalStateException("活动已结束");
    }
    if (!rateLimitService.allowActivityRequest(activityId)) {
      throw new BizException(42901, "请求过于频繁，请稍后重试");
    }

    String requestId = UUID.randomUUID().toString().replace("-", "");
    String stockKey = RedisKeys.stockKey(activityId, skuId);
    String userKey = RedisKeys.userKey(activityId, skuId, userId);
    Long result = redisTemplate.execute(seckillScript, List.of(stockKey, userKey), String.valueOf(userKeyTtlSeconds));
    if (result == null) {
      throw new IllegalStateException("系统繁忙");
    }
    if (result == -1) {
      throw new IllegalStateException("库存不足");
    }
    if (result == -2) {
      throw new IllegalStateException("重复下单");
    }
    if (result == -3) {
      throw new IllegalStateException("库存未预热");
    }

    SeckillOrderRequest request = new SeckillOrderRequest();
    request.setRequestId(requestId);
    request.setUserId(userId);
    request.setActivityId(activityId);
    request.setSkuId(skuId);
    request.setStatus(RequestStatus.NEW);
    request.setCreatedAt(LocalDateTime.now());
    try {
      requestRepository.save(request);
    } catch (RuntimeException ex) {
      compensateRedis(activityId, skuId, userId);
      throw ex;
    }

    SeckillOrderMessage message = new SeckillOrderMessage(requestId, userId, activityId, skuId);
    String traceId = MDC.get("traceId");
    if (TransactionSynchronizationManager.isActualTransactionActive()) {
      TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
        @Override
        public void afterCommit() {
          publishOrderMessage(message, traceId);
        }
      });
    } else {
      publishOrderMessage(message, traceId);
    }
    return requestId;
  }

  private void publishOrderMessage(SeckillOrderMessage message, String traceId) {
    CorrelationData correlationData = new CorrelationData(message.requestId());
    rabbitTemplate.convertAndSend(
      RabbitConfig.ORDER_EXCHANGE,
      RabbitConfig.ORDER_ROUTING_KEY,
      message,
      m -> {
        m.getMessageProperties().setMessageId(message.requestId());
        m.getMessageProperties().setHeader("requestId", message.requestId());
        if (traceId != null && !traceId.isBlank()) {
          m.getMessageProperties().setHeader("traceId", traceId);
        }
        return m;
      },
      correlationData
    );
    log.info("Publish order message, requestId={}", message.requestId());
  }

  private void compensateRedis(Long activityId, Long skuId, Long userId) {
    String stockKey = RedisKeys.stockKey(activityId, skuId);
    String userKey = RedisKeys.userKey(activityId, skuId, userId);
    redisTemplate.opsForValue().increment(stockKey);
    redisTemplate.delete(userKey);
  }
}
