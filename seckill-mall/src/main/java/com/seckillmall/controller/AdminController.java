package com.seckillmall.controller;

import com.seckillmall.domain.Activity;
import com.seckillmall.domain.ActivityStatus;
import com.seckillmall.dto.ApiResponse;
import com.seckillmall.dto.CreateActivityDto;
import com.seckillmall.dto.PreloadStockDto;
import com.seckillmall.service.AdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {
  private final AdminService adminService;

  @PostMapping("/activities")
  public ApiResponse<Activity> createActivity(@Valid @RequestBody CreateActivityDto dto) {
    return ApiResponse.success(adminService.createActivity(dto));
  }

  @PostMapping("/stock/preload")
  public ApiResponse<String> preload(@Valid @RequestBody PreloadStockDto dto) {
    adminService.preloadStock(dto.activityId(), dto.skuId());
    return ApiResponse.success("OK");
  }

  @PostMapping("/activities/{id}/status/{status}")
  public ApiResponse<Activity> updateStatus(@PathVariable Long id, @PathVariable ActivityStatus status) {
    return ApiResponse.success(adminService.updateStatus(id, status));
  }
}
