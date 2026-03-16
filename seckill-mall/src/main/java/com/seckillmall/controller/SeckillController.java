package com.seckillmall.controller;

import com.seckillmall.dto.ApiResponse;
import com.seckillmall.dto.OrderView;
import com.seckillmall.dto.SeckillRequestDto;
import com.seckillmall.service.OrderService;
import com.seckillmall.service.SeckillService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/seckill")
@RequiredArgsConstructor
public class SeckillController {
  private final SeckillService seckillService;
  private final OrderService orderService;

  @PostMapping("/request")
  public ApiResponse<String> request(@Valid @RequestBody SeckillRequestDto dto) {
    String requestId = seckillService.requestSeckill(dto.userId(), dto.activityId(), dto.skuId());
    return ApiResponse.success(requestId);
  }

  @GetMapping("/orders/{requestId}")
  public ApiResponse<OrderView> query(@PathVariable String requestId) {
    return orderService.findOrderView(requestId)
      .map(ApiResponse::success)
      .orElseGet(() -> ApiResponse.failure("订单不存在"));
  }
}
