# 智慧生活 - 智能本地家政服务平台

基于 Spring Cloud 微服务架构的 O2O 家政服务平台，提供家政服务下单、抢单派单、支付结算、营销活动等全流程数字化解决方案。

## 项目架构

```
┌──────────────────────────────────────────────────────────────────┐
│                          Nginx / API Gateway                      │
│                     jzo2o-gateway (Spring Cloud Gateway)           │
└───────────────┬──────────────────────────────────────────────────┘
                │
    ┌───────────┼───────────┬───────────┬───────────┬──────────────┐
    │           │           │           │           │              │
    ▼           ▼           ▼           ▼           ▼              ▼
┌────────┐ ┌─────────┐ ┌───────┐ ┌────────┐ ┌─────────┐   ┌──────────┐
│Foundation│ Customer │ │Publics│ │Orders  │ │ Market  │   │  Trade   │
│ 运营基础 │ 客户中心 │ │ 公共服务│ │ 订单中心│ │ 营销中心 │   │ 支付中心  │
└───┬────┘ └───┬─────┘ └───┬───┘ └───┬────┘ └───┬─────┘   └────┬─────┘
    │           │           │           │           │              │
    └───────────┴───────────┴───────────┴───────────┴──────────────┘
                                  │
          ┌───────────────────────┼───────────────────────┐
          ▼                       ▼                       ▼
    ┌──────────┐          ┌──────────────┐         ┌──────────┐
    │  MySQL   │          │    Redis      │         │  Nacos   │
    │  数据库   │          │  缓存/分布式锁 │         │注册/配置中心│
    └──────────┘          └──────────────┘         └──────────┘
          │                       │                       │
    ┌──────────┐          ┌──────────────┐         ┌──────────┐
    │Elasticsearch│       │  RabbitMQ    │         │  Seata   │
    │  搜索引擎   │        │   消息队列    │         │ 分布式事务 │
    └──────────┘          └──────────────┘         └──────────┘
                                  │
                          ┌──────────────┐
                          │    Canal     │
                          │  MySQL同步到MQ│
                          └──────────────┘
```

## 技术栈

| 类别 | 技术 | 版本 |
|------|------|------|
| 基础框架 | Spring Boot | 2.7.10 |
| 微服务 | Spring Cloud | 2021.0.4 |
| 微服务 | Spring Cloud Alibaba | 2021.0.1.0 |
| 注册/配置中心 | Nacos | 1.4.1 |
| 网关 | Spring Cloud Gateway | 3.1.4 |
| ORM | MyBatis-Plus | 3.4.3 |
| 分页 | PageHelper | 5.1.11 |
| 数据库 | MySQL | 8.0 |
| 缓存 | Redis + Redisson | 6.2.7 / 3.17.7 |
| 搜索引擎 | Elasticsearch | 7.17.7 |
| 消息队列 | RabbitMQ | 3.9.17 |
| 分布式事务 | Seata | 1.5.2 |
| 分库分表 | ShardingSphere-JDBC | 5.4.0 |
| 定时任务 | XXL-JOB | 2.3.0 |
| 状态机 | Spring Statemachine | 2.5.1 |
| 服务调用 | OpenFeign | - |
| 接口文档 | Knife4j / Swagger | 3.0.3 |
| 对象映射 | MapStruct | 1.3.1 |
| 工具库 | Hutool | 5.7.18 |
| 简化开发 | Lombok | 1.18.32 |
| 支付 | 微信支付 V3 / 支付宝 | - |
| 短信 | 阿里云 SMS | - |
| 对象存储 | 阿里云 OSS | - |
| 地图 | 高德地图 API | - |
| 数据同步 | Canal | - |
| 限流熔断 | Sentinel | 1.8.5 |

## 项目结构

```
jzo2o/
├── jzo2o-code/                          # 业务模块
│   ├── jzo2o-api/                       # Feign API 接口定义
│   ├── jzo2o-gateway/                   # 网关服务 (端口 11500)
│   ├── jzo2o-foundations/               # 运营基础服务 (端口 11509)
│   │   └── 管理服务类型、服务项、区域配置
│   ├── jzo2o-customer/                  # 客户中心服务 (端口 11502)
│   │   └── 用户管理、服务人员认证、地址簿、评价
│   ├── jzo2o-publics/                   # 公共服务 (端口 11503)
│   │   └── 短信验证码、微信登录、地图服务
│   ├── jzo2o-orders/                    # 订单中心
│   │   ├── jzo2o-orders-base/           # 订单基础模块
│   │   ├── jzo2o-orders-manager/        # 订单管理服务 (端口 11504)
│   │   ├── jzo2o-orders-dispatch/       # 订单派单服务
│   │   ├── jzo2o-orders-seize/          # 订单抢单服务
│   │   └── jzo2o-orders-history/        # 历史订单服务
│   ├── jzo2o-market/                    # 营销中心服务 (端口 11510)
│   │   └── 优惠券活动管理、抢券
│   └── jzo2o-trade/                     # 支付中心服务
│       └── 微信/支付宝扫码支付、支付回调
│
└── jzo2o-framework/                     # 框架/基础设施模块
    ├── jzo2o-parent/                    # 父 POM，统一依赖管理
    ├── jzo2o-common/                    # 公共工具类、异常、常量
    ├── jzo2o-mvc/                       # MVC 配置（拦截器、过滤器、序列化）
    ├── jzo2o-mysql/                     # MyBatis-Plus 配置、分页插件
    ├── jzo2o-redis/                     # Redis 配置、分布式锁、缓存工具
    ├── jzo2o-es/                        # Elasticsearch 模板封装
    ├── jzo2o-rabbitmq/                  # RabbitMQ 消息客户端封装
    ├── jzo2o-knife4j-web/               # Knife4j 接口文档配置
    ├── jzo2o-canal-sync/                # Canal 数据同步监听
    ├── jzo2o-seata/                     # Seata 分布式事务配置
    ├── jzo2o-sentinel/                  # Sentinel 限流熔断配置
    ├── jzo2o-shardingsphere-jdbc/       # ShardingSphere 分库分表配置
    ├── jzo2o-statemachine/              # 状态机框架（订单状态流转）
    ├── jzo2o-thirdparty/                # 第三方服务（微信、阿里云OSS、高德地图）
    └── jzo2o-xxl-job/                   # XXL-JOB 定时任务配置
```

## 业务模块说明

### jzo2o-gateway (网关服务)
- Spring Cloud Gateway 实现统一入口
- 集成 JWT Token 鉴权
- 全局跨域处理
- 路由转发到各微服务
- 白名单路径配置（登录、注册、Swagger 文档等）

### jzo2o-foundations (运营基础服务)
- 区域管理（城市、区域 CRUD、激活/禁用）
- 服务类型管理（保洁清洗、日常维修、家居服务等）
- 服务项管理（开荒保洁、日常保洁、空调维修等）
- 服务管理（区域服务上下架、置顶/取消热门、价格调整）
- 首页服务分类聚合展示

### jzo2o-customer (客户中心)
- 普通用户管理（微信登录注册、手机号绑定）
- 服务人员/机构管理（注册、登录、认证）
- 资质认证管理（身份证上传、审核）
- 地址簿管理（支持高德地图经纬度获取）
- 服务技能管理
- 评价管理

### jzo2o-publics (公共服务)
- 短信验证码发送与校验
- 微信小程序 code 换 OpenId
- 微信手机号授权
- 高德地图逆地理编码

### jzo2o-orders (订单中心)
- **orders-manager**: 订单创建、支付、查询、取消
- **orders-dispatch**: 订单自动派单逻辑
- **orders-seize**: 服务人员抢单逻辑
- **orders-history**: 历史订单归档同步
- **orders-base**: 订单实体、Mapper、公用服务

### jzo2o-market (营销中心)
- 优惠券活动创建与管理
- 活动状态自动变更（XXL-JOB 定时任务）
- 优惠券领取（抢券）
- 优惠券核销
- 活动预热缓存到 Redis

### jzo2o-trade (支付中心)
- 微信 Native 扫码支付（V3 API）
- 支付宝扫码支付
- 支付回调处理（微信/支付宝通知）
- 支付渠道管理（商户号配置）
- 二维码生成（带 Logo）

## 环境搭建

### 前置依赖

以下中间件需要提前启动（Docker Compose 推荐）：

| 中间件 | 端口 | 用途 |
|--------|------|------|
| MySQL 8.0 | 3306 | 关系数据库 |
| Redis 6.2 | 6379 | 缓存/分布式锁 |
| Nacos 1.4 | 8848 | 注册中心/配置中心 |
| RabbitMQ 3.9 | 5672/15672 | 消息队列 |
| Elasticsearch 7.17 | 9200 | 搜索引擎 |
| XXL-JOB 2.3 | 8088 | 定时任务调度 |
| Canal | 11111 | MySQL Binlog 同步 |

### Docker 启动中间件

```bash
# MySQL
docker run -d --name mysql -p 3306:3306 \
  -e MYSQL_ROOT_PASSWORD=root \
  mysql:8.0.26

# Redis
docker run -d --name redis -p 6379:6379 \
  redis:6.2.7

# Nacos (单机模式)
docker run -d --name nacos -p 8848:8848 \
  -e MODE=standalone \
  nacos/nacos-server:1.4.1

# RabbitMQ (带延迟插件)
docker run -d --name rabbitmq \
  -p 5672:5672 -p 15672:15672 \
  registry.cn-hangzhou.aliyuncs.com/itheima/rabbitmq:3.9.17-management-delayed

# Elasticsearch
docker run -d --name elasticsearch \
  -p 9200:9200 -p 9300:9300 \
  -e "discovery.type=single-node" \
  elasticsearch:7.17.7

# XXL-JOB
docker run -d --name xxl-job-admin -p 8088:8080 \
  -e PARAMS="--spring.datasource.url=jdbc:mysql://host.docker.internal:3306/xxl_job?Unicode=true&characterEncoding=UTF-8" \
  xuxueli/xxl-job-admin:2.3.1
```

### Nacos 配置

在 Nacos 控制台 (`http://127.0.0.1:8848/nacos`，账号 nacos/nacos) 中创建以下共享配置：

| Data ID | Group | 内容 |
|---------|-------|------|
| `shared-mysql.yaml` | DEFAULT_GROUP | MySQL 数据源配置 |
| `shared-redis.yaml` | DEFAULT_GROUP | Redis 连接配置 |
| `shared-rabbitmq.yaml` | DEFAULT_GROUP | RabbitMQ 连接配置 |
| `shared-es.yaml` | DEFAULT_GROUP | Elasticsearch 连接配置 |
| `shared-xxl-job.yaml` | DEFAULT_GROUP | XXL-JOB 连接配置 |
| `shared-spring.yaml` | DEFAULT_GROUP | Spring 公用配置 |

示例 `shared-mysql.yaml`:

```yaml
spring:
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://127.0.0.1:3306/${mysql.db-name}?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai
    username: root
    password: root
```

### 数据库初始化

在 MySQL 中创建对应数据库：

```sql
CREATE DATABASE IF NOT EXISTS `jzo2o-foundations` DEFAULT CHARACTER SET utf8mb4;
CREATE DATABASE IF NOT EXISTS `jzo2o-customer` DEFAULT CHARACTER SET utf8mb4;
CREATE DATABASE IF NOT EXISTS `jzo2o-orders` DEFAULT CHARACTER SET utf8mb4;
CREATE DATABASE IF NOT EXISTS `jzo2o-market` DEFAULT CHARACTER SET utf8mb4;
CREATE DATABASE IF NOT EXISTS `jzo2o-trade` DEFAULT CHARACTER SET utf8mb4;
CREATE DATABASE IF NOT EXISTS `jzo2o-publics` DEFAULT CHARACTER SET utf8mb4;
```

数据库建表 SQL 请参考各模块 `resources/sql/` 目录。

### 启动顺序

推荐按以下顺序启动各服务：

```
1. Nacos (注册/配置中心必须先启动)
2. MySQL、Redis、RabbitMQ、Elasticsearch (基础设施)
3. XXL-JOB (定时任务)
4. jzo2o-gateway       (网关，端口 11500)
5. jzo2o-foundations   (运营基础，端口 11509)
6. jzo2o-publics       (公共服务，端口 11503)
7. jzo2o-customer      (客户中心，端口 11502)
8. jzo2o-trade         (支付中心)
9. jzo2o-market        (营销中心，端口 11510)
10. jzo2o-orders-manager (订单管理，端口 11504)
11. jzo2o-orders-dispatch (订单派单)
12. jzo2o-orders-seize   (订单抢单)
13. jzo2o-orders-history (历史订单)
```

### 配置修改

每个模块的 `bootstrap-dev.yml` 需要配置 Nacos 地址：

```yaml
spring:
  cloud:
    nacos:
      server-addr: 127.0.0.1:8848    # 本地开发改为 127.0.0.1
      username: nacos
      password: nacos
```

## 核心业务流程

### 用户下单流程

```
用户选择服务 → 选择地址 → 选择预约时间 → 创建订单(待支付)
    → 选择支付方式(微信/支付宝) → 生成支付二维码
    → 用户扫码支付 → 支付回调 → 订单状态变更为派单中
    → 系统自动派单/服务人员抢单 → 订单状态变更为待服务
    → 服务人员上门服务 → 服务完成 → 用户评价 → 订单完成
```

### 订单状态机

```
待支付(0) → 派单中(100) → 待服务(200) → 服务中(300) → 待评价(400) → 完成(500)
    ↓                      ↓
  已取消(600)           已关闭(700)
```

### 服务数据同步

```
MySQL Binlog → Canal 监听 → RabbitMQ → 消费者 → Elasticsearch
```

服务数据通过 Canal 实时同步到 Elasticsearch，用于首页搜索和展示。

## 接口文档

各服务启动后访问 Knife4j 文档：

| 服务 | 文档地址 |
|------|---------|
| 网关聚合 | `http://127.0.0.1:11500/doc.html` |
| Foundations | `http://127.0.0.1:11509/foundations/doc.html` |
| Customer | `http://127.0.0.1:11502/customer/doc.html` |
| Publics | `http://127.0.0.1:11503/publics/doc.html` |
| Orders Manager | `http://127.0.0.1:11504/orders-manager/doc.html` |
| Market | `http://127.0.0.1:11510/market/doc.html` |

## 开发规范

### 包结构约定

```
com.jzo2o.{module}
├── controller/
│   ├── consumer/     # 用户端接口
│   ├── operation/   # 运营端接口
│   ├── inner/       # 内部 Feign 调用接口
│   ├── open/        # 公开接口（无需认证）
│   ├── worker/      # 服务人员端接口
│   └── agency/      # 机构端接口
├── service/         # 服务接口与实现
├── mapper/          # MyBatis Mapper
├── model/
│   ├── domain/      # 实体类
│   └── dto/
│       ├── request/ # 请求 DTO
│       └── response/# 响应 DTO
├── handler/         # 消息处理器
└── config/          # 配置类
```

### 依赖注入

项目统一使用 `@Resource` 注解进行依赖注入。

### 异常处理

- `ForbiddenOperationException` — 业务异常（如服务不存在、订单已支付）
- `BadRequestException` — 参数校验异常
- `CommonException` — 通用异常（带错误码）

## 常见问题

### 1. 启动报 `Cannot load driver class: org.apache.shardingsphere.driver.ShardingSphereDriver`

在 `bootstrap.yml` 中注释掉 `shared-spring-seata.yaml` 的引用，或添加 `jzo2o-shardingsphere-jdbc` 依赖。

### 2. Nacos 连接超时

确认 `bootstrap-dev.yml` 中 `server-addr` 指向正确的 Nacos 地址（本地为 `127.0.0.1:8848`）。

### 3. Lombok 编译报错

Lombok 版本与 JDK 版本不匹配。JDK 21 需要 Lombok ≥ 1.18.30，本项目已升级至 1.18.32。

### 4. XXL-JOB 活动状态不更新

活动状态的自动变更依赖 XXL-JOB 定时任务 `updateActivityStatus`，需在 XXL-JOB 管理后台配置并启动该任务。

### 5. Seata 报 `can not get cluster name`

Seata Server 未启动或配置不正确。本地开发可在 `bootstrap.yml` 中将 `seata.enabled` 设为 `false`。

## License

本项目仅供学习参考使用。
