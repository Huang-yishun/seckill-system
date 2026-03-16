package com.seckillmall.service;

import com.seckillmall.domain.SeckillStock;
import com.seckillmall.repository.SeckillStockRepository;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class InventoryService {
  private final SeckillStockRepository stockRepository;

  @Transactional
  public void deduct(Long activityId, Long skuId) {
    SeckillStock stock = stockRepository.findByActivityIdAndSkuId(activityId, skuId).orElseThrow();
    if (stock.getAvailableStock() <= 0) {
      throw new IllegalStateException("库存不足");
    }
    stock.setAvailableStock(stock.getAvailableStock() - 1);
    stock.setUpdatedAt(LocalDateTime.now());
    stockRepository.save(stock);
  }

  @Transactional
  public void rollback(Long activityId, Long skuId) {
    SeckillStock stock = stockRepository.findByActivityIdAndSkuId(activityId, skuId).orElseThrow();
    stock.setAvailableStock(stock.getAvailableStock() + 1);
    stock.setUpdatedAt(LocalDateTime.now());
    stockRepository.save(stock);
  }
}
