package com.seckillmall.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.script.RedisScript;

@Configuration
public class RedisConfig {
  private static final String SECKILL_LUA = """
    local stockKey = KEYS[1]
    local userKey = KEYS[2]
    local ttl = tonumber(ARGV[1])
    if (redis.call('exists', stockKey) == 0) then
      return -3
    end
    local stock = tonumber(redis.call('get', stockKey))
    if (stock <= 0) then
      return -1
    end
    if (redis.call('exists', userKey) == 1) then
      return -2
    end
    redis.call('decr', stockKey)
    redis.call('set', userKey, 1, 'EX', ttl)
    return 1
    """;

  @Bean
  public RedisScript<Long> seckillScript() {
    return RedisScript.of(SECKILL_LUA, Long.class);
  }
}
