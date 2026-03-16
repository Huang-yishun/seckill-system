package com.seckillmall.service;

import com.seckillmall.domain.Activity;
import com.seckillmall.domain.ActivityStatus;
import com.seckillmall.domain.SeckillStock;
import com.seckillmall.dto.CreateActivityDto;
import com.seckillmall.repository.ActivityRepository;
import com.seckillmall.repository.SeckillStockRepository;
import com.seckillmall.util.RedisKeys;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminService {
  private final ActivityRepository activityRepository;
  private final SeckillStockRepository stockRepository;
  private final StringRedisTemplate redisTemplate;

  @Value("${seckill.redis.user-key-ttl-seconds:7200}")
  private long userKeyTtlSeconds;

  @Transactional
  public Activity createActivity(CreateActivityDto dto) {
    Activity activity = new Activity();
    activity.setName(dto.name());
    activity.setStartTime(dto.startTime());
    activity.setEndTime(dto.endTime());
    activity.setLimitPerUser(dto.limitPerUser());
    activity.setStatus(ActivityStatus.NOT_STARTED);
    activity.setCreatedAt(LocalDateTime.now());
    Activity saved = activityRepository.save(activity);

    SeckillStock stock = new SeckillStock();
    stock.setActivityId(saved.getId());
    stock.setSkuId(dto.skuId());
    stock.setTotalStock(dto.totalStock());
    stock.setAvailableStock(dto.totalStock());
    stock.setCreatedAt(LocalDateTime.now());
    stock.setUpdatedAt(LocalDateTime.now());
    stockRepository.save(stock);

    preloadStock(saved.getId(), dto.skuId());
    return saved;
  }

  public void preloadStock(Long activityId, Long skuId) {
    Optional<SeckillStock> stockOpt = stockRepository.findByActivityIdAndSkuId(activityId, skuId);
    stockOpt.ifPresent(stock -> {
      String stockKey = RedisKeys.stockKey(activityId, skuId);
      redisTemplate.opsForValue().set(stockKey, String.valueOf(stock.getAvailableStock()));
      long ttl = Math.max(userKeyTtlSeconds, 600);
      long activityTtl = activityTtlSeconds(activityId);
      if (activityTtl > 0) {
        ttl = Math.max(ttl, activityTtl);
      }
      redisTemplate.expire(stockKey, java.time.Duration.ofSeconds(ttl));
    });
  }

  @Transactional
  public Activity updateStatus(Long activityId, ActivityStatus status) {
    Activity activity = activityRepository.findById(activityId).orElseThrow();
    activity.setStatus(status);
    return activityRepository.save(activity);
  }

  private long activityTtlSeconds(Long activityId) {
    return activityRepository.findById(activityId)
      .map(activity -> {
        LocalDateTime end = activity.getEndTime();
        if (end == null) {
          return 0L;
        }
        long seconds = end.toEpochSecond(ZoneOffset.UTC) - LocalDateTime.now().toEpochSecond(ZoneOffset.UTC);
        return Math.max(seconds, 0L);
      })
      .orElse(0L);
  }
}
