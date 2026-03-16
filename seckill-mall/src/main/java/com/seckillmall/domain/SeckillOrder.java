package com.seckillmall.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "seckill_order")
public class SeckillOrder {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(unique = true)
  private String orderNo;

  @Column(unique = true)
  private String requestId;

  private Long userId;

  private Long activityId;

  private Long skuId;

  @Enumerated(EnumType.STRING)
  private OrderStatus status;

  private LocalDateTime payExpiredAt;

  private LocalDateTime createdAt;
}
