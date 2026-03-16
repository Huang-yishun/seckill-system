package com.seckillmall.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "seckill_stock")
public class SeckillStock {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  private Long activityId;

  private Long skuId;

  private Integer totalStock;

  private Integer availableStock;

  @Version
  private Long version;

  private LocalDateTime createdAt;

  private LocalDateTime updatedAt;
}
