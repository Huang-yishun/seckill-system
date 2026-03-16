package com.seckillmall.messaging;

import java.io.Serializable;

public record SeckillOrderMessage(
  String requestId,
  Long userId,
  Long activityId,
  Long skuId
) implements Serializable {
}
