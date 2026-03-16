package com.seckillmall.dto;

import com.seckillmall.domain.OrderStatus;

public record OrderView(
  String requestId,
  String orderNo,
  OrderStatus status
) {
}
