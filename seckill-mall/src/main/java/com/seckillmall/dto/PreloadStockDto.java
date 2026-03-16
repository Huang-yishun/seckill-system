package com.seckillmall.dto;

import jakarta.validation.constraints.NotNull;

public record PreloadStockDto(
  @NotNull Long activityId,
  @NotNull Long skuId
) {
}
