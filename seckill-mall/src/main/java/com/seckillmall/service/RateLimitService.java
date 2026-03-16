package com.seckillmall.service;

import com.seckillmall.util.RedisKeys;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RateLimitService {
  private final StringRedisTemplate redisTemplate;

  @Value("${seckill.rate-limit.per-second:200}")
  private long perSecondLimit;

  public boolean allowActivityRequest(Long activityId) {
    String key = RedisKeys.activityRateLimitKey(activityId);
    Long count = redisTemplate.opsForValue().increment(key);
    if (count == null) {
      return true;
    }
    if (count == 1L) {
      redisTemplate.expire(key, Duration.ofSeconds(1));
    }
    return count <= perSecondLimit;
  }
}
