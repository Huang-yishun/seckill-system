# Seckill Mall - 高并发秒杀系统实战

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.5-brightgreen)
![MySQL](https://img.shields.io/badge/MySQL-8-blue)
![Redis](https://img.shields.io/badge/Redis-7-red)
![RabbitMQ](https://img.shields.io/badge/RabbitMQ-3-orange)
![Build](https://img.shields.io/badge/Build-Maven-blueviolet)
![License](https://img.shields.io/badge/License-Learning-lightgrey)

一个可运行、可演示、可压测的 Java 后端秒杀项目，聚焦高并发下的库存一致性、消息可靠性、请求限流与可观测性。


---

## 目录

- [项目亮点](#项目亮点)
- [技术栈](#技术栈)
- [项目结构](#项目结构)
- [快速开始](#快速开始)
- [架构时序图](#架构时序图)
- [核心配置说明](#核心配置说明)
- [演示手册](#演示手册)
- [压测结果模板](#压测结果模板)
- [测试](#测试)
- [当前状态与路线图](#当前状态与路线图)
- [License](#license)

---

## 项目亮点

### 核心链路完整
- 活动创建 → 预热库存 → 秒杀请求 → MQ 异步下单 → 订单查询。

### 高并发防超卖
- Redis Lua 原子校验与扣减（库存不足、重复下单、未预热统一返回）。
- MySQL 订单/库存数据落地，保障最终一致。

### 消息可靠性（已落地）
- Publisher Confirm / Return 回调。
- 消费端重试（指数退避）+ 死信队列（DLQ）。
- 事务提交后发消息，避免事务回滚但消息已发。

### 一致性补偿（已落地）
- Redis 扣减后若 DB 保存失败，立即执行 Redis 回补。

### 可观测性（已落地）
- `traceId` 贯穿 HTTP 请求与 MQ 消费链路（MDC + Header 透传）。

### 并发治理（已落地）
- 活动维度 Redis 限流（每秒阈值可配置）。
- 超限返回标准业务码 `42901`。

---

## 技术栈

- Java 21
- Spring Boot 3.2.5
- Spring Data JPA
- MySQL 8
- Redis 7
- RabbitMQ 3 (management)
- Maven
- Docker Compose

---

## 项目结构

```text
.
├─ docker-compose.yml
├─ demo_seckill.ps1
├─ README.md
└─ seckill-mall
   ├─ pom.xml
   └─ src/main/java/com/seckillmall
      ├─ config        # Redis/Rabbit/TraceId 配置
      ├─ controller    # 管理端与秒杀接口
      ├─ domain        # 实体与状态枚举
      ├─ dto           # 接口入参与统一返回
      ├─ messaging     # 消息体与消费者
      ├─ repository    # 数据访问层
      ├─ service       # 核心业务逻辑
      └─ util          # Redis Key 等工具
```

---

## 快速开始

### 1) 环境要求
- Docker Desktop
- JDK 21
- Maven 3.9+

### 2) 启动基础依赖（MySQL / Redis / RabbitMQ）

```powershell
docker compose up -d
docker compose ps
```

### 3) 启动后端服务

```powershell
cd .\seckill-mall
mvn spring-boot:run
```

启动后访问：
- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- RabbitMQ 管理台: `http://localhost:15672`（guest / guest）

### 4) 一键演示脚本

```powershell
powershell -ExecutionPolicy Bypass -File .\demo_seckill.ps1
```

脚本自动完成：
- 创建活动
- 启动活动
- 模拟并发请求
- 验证幂等行为
- 查询订单状态

---

## 架构时序图

```mermaid
sequenceDiagram
    participant C as Client
    participant A as API(Server)
    participant R as Redis(Lua)
    participant DB as MySQL
    participant MQ as RabbitMQ
    participant W as OrderConsumer

    C->>A: POST /api/seckill/request
    A->>R: Lua校验+防重+扣减
    R-->>A: OK / FAIL
    A->>DB: 保存请求记录(NEW)
    A-->>C: 返回requestId
    A->>MQ: 事务提交后发送消息
    MQ->>W: 投递下单消息
    W->>DB: 扣减DB库存+创建订单
    W-->>DB: 更新请求状态 SUCCESS/FAILED
    W->>R: 失败时回补库存与用户标记
```

---

## 核心配置说明

`seckill-mall/src/main/resources/application.yml` 可调整：

- `seckill.rate-limit.per-second`：活动维度每秒限流阈值
- `seckill.mq.retry.max-attempts`：消费重试次数
- `seckill.mq.retry.initial-interval-ms`：首次重试间隔
- `seckill.mq.retry.multiplier`：重试间隔倍率
- `seckill.mq.retry.max-interval-ms`：最大重试间隔
- `seckill.order.pay-timeout-minutes`：订单支付超时时间

---

## 演示手册

### 限流演示
- 将 `per-second` 临时改小（如 2），快速连续请求秒杀接口。
- 观察返回码 `42901` 与提示“请求过于频繁”。

### TraceId 演示
- 请求时自定义 Header：`X-Trace-Id: interview-demo-001`。
- 观察服务日志中同一 `traceId` 串联请求与消费链路。

### MQ 重试 + DLQ 演示
- 人为制造消费异常（临时抛出运行时异常）。
- 观察重试日志后消息进入 `seckill.order.dlq`。
- 在 RabbitMQ 管理台查看 DLQ 堆积证据。

### 一致性补偿演示
- 在请求记录保存处模拟异常，观察 Redis 库存和 userKey 回补。

---


### 压测环境

| 项目 | 配置 |
|---|---|
| 机器 |  Lenovo XiaoXinPro 16ACH |
| JDK | 21 |
| MySQL | 8.0 |
| Redis | 7.0 |
| RabbitMQ | 3-management |
| 压测工具 | JMeter 5.6.3 |

### 场景 A：单活动 1000 并发，库存 500

| 指标 | 数值 |
|---|---|
| 总请求数 | TBD |
| 成功请求数 | TBD |
| 失败请求数 | TBD |
| QPS | TBD |
| 平均 RT | TBD |
| P95 RT | TBD |
| P99 RT | TBD |
| 超卖数量 | 0 |

### 场景 B：限流阈值 200/s

| 指标 | 数值 |
|---|---|
| 总请求数 | TBD |
| 限流命中数（42901） | TBD |
| 限流命中率 | TBD |

### 结果截图

- `docs/benchmark/scene-a-summary.png`（可选）
- `docs/benchmark/scene-b-rate-limit.png`（可选）
- `docs/benchmark/rabbitmq-dlq.png`（可选）
- `docs/benchmark/db-reconcile.png`（可选）

---

## 测试

在 `seckill-mall` 目录执行：

```powershell
mvn test
```

当前已覆盖：
- 限流逻辑单元测试
- TraceId 过滤器测试
- 不超卖
- 幂等
- 超时回补
- 并发最终一致性

---



## 当前状态与路线图

### 已完成
- 秒杀核心链路
- MQ 可靠性基础能力
- 一致性补偿关键路径
- 活动维度限流
- TraceId 可观测链路

### 计划中
- 失败消息落库与后台重放
- 指标体系（成功率 / 失败率 / 回补次数 / MQ 积压）
- 压测报告沉淀（QPS / P95 / 成功率）
- 更多集成测试场景

---

## License

Copyright (c) 2026. All Rights Reserved.
