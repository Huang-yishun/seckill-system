package com.seckillmall.repository;

import com.seckillmall.domain.SeckillStock;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeckillStockRepository extends JpaRepository<SeckillStock, Long> {
  Optional<SeckillStock> findByActivityIdAndSkuId(Long activityId, Long skuId);
}
