package com.seckillmall.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public record CreateActivityDto(
  @NotBlank String name,
  @NotNull LocalDateTime startTime,
  @NotNull LocalDateTime endTime,
  @NotNull @Min(1) Integer limitPerUser,
  @NotNull Long skuId,
  @NotNull @Min(1) Integer totalStock
) {
}
