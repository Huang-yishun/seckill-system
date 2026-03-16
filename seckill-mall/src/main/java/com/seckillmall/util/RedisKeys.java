package com.seckillmall.util;

public class RedisKeys {
  public static String stockKey(Long activityId, Long skuId) {
    return "seckill:stock:" + activityId + ":" + skuId;
  }

  public static String userKey(Long activityId, Long skuId, Long userId) {
    return "seckill:user:" + activityId + ":" + skuId + ":" + userId;
  }

  public static String activityRateLimitKey(Long activityId) {
    return "seckill:rate:" + activityId;
  }
}
