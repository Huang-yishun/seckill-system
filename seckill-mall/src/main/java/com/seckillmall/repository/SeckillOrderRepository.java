package com.seckillmall.repository;

import com.seckillmall.domain.OrderStatus;
import com.seckillmall.domain.SeckillOrder;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeckillOrderRepository extends JpaRepository<SeckillOrder, Long> {
  Optional<SeckillOrder> findByRequestId(String requestId);

  List<SeckillOrder> findByStatusAndPayExpiredAtBefore(OrderStatus status, LocalDateTime time);
}
