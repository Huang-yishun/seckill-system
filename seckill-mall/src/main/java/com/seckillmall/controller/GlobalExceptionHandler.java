package com.seckillmall.controller;

import com.seckillmall.dto.ApiResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {
  @ExceptionHandler(BizException.class)
  public ApiResponse<String> handleBiz(BizException ex) {
    return ApiResponse.failure(ex.getCode(), ex.getMessage());
  }

  @ExceptionHandler(IllegalStateException.class)
  public ApiResponse<String> handleIllegalState(IllegalStateException ex) {
    return ApiResponse.failure(ex.getMessage());
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ApiResponse<String> handleInvalidArgs(MethodArgumentNotValidException ex) {
    String message = ex.getBindingResult().getAllErrors().stream()
      .findFirst()
      .map(error -> error.getDefaultMessage() == null ? "参数校验失败" : error.getDefaultMessage())
      .orElse("参数校验失败");
    return ApiResponse.failure(40001, message);
  }
}
