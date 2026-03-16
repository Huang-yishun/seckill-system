package com.seckillmall.dto;

import jakarta.validation.constraints.NotNull;

public record SeckillRequestDto(
  @NotNull Long userId,
  @NotNull Long activityId,
  @NotNull Long skuId
) {
}
