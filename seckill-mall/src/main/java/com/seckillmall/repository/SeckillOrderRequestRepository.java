package com.seckillmall.repository;

import com.seckillmall.domain.SeckillOrderRequest;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeckillOrderRequestRepository extends JpaRepository<SeckillOrderRequest, Long> {
  Optional<SeckillOrderRequest> findByRequestId(String requestId);
}
