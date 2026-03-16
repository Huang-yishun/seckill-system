package com.seckillmall.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class RateLimitServiceTest {
  @Mock
  private StringRedisTemplate redisTemplate;

  @Mock
  private ValueOperations<String, String> valueOperations;

  private RateLimitService rateLimitService;

  @BeforeEach
  void setUp() {
    rateLimitService = new RateLimitService(redisTemplate);
    ReflectionTestUtils.setField(rateLimitService, "perSecondLimit", 2L);
    when(redisTemplate.opsForValue()).thenReturn(valueOperations);
  }

  @Test
  void shouldRejectWhenExceededLimit() {
    when(valueOperations.increment(anyString())).thenReturn(1L, 2L, 3L);
    when(redisTemplate.expire(anyString(), any(Duration.class))).thenReturn(Boolean.TRUE);

    assertTrue(rateLimitService.allowActivityRequest(1001L));
    assertTrue(rateLimitService.allowActivityRequest(1001L));
    assertFalse(rateLimitService.allowActivityRequest(1001L));

    verify(redisTemplate, times(1)).expire(anyString(), any(Duration.class));
  }
}
