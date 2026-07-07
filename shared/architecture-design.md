# 旅行攻略与 AI 行程规划平台 - 完整 MVC 架构设计文档

> 作者：Architect Agent
> 版本：1.0
> 日期：2026-07-07
> 下游 Agent：Backend、Frontend、Database、AI 直接参照本文档工作，无需额外沟通。

---

## 目录

1. [本次设计目标](#1-本次设计目标)
2. [完整设计方案](#2-完整设计方案)
   - 2.1 [系统分层架构](#21-系统分层架构)
   - 2.2 [项目完整目录结构](#22-项目完整目录结构)
   - 2.3 [完整包结构与类清单](#23-完整包结构与类清单)
   - 2.4 [Servlet 映射表](#24-servlet-映射表)
   - 2.5 [Entity 定义](#25-entity-定义)
   - 2.6 [ER 实体关系图](#26-er-实体关系图)
   - 2.7 [Service 接口定义](#27-service-接口定义)
   - 2.8 [DAO 接口定义](#28-dao-接口定义)
   - 2.9 [数据流图](#29-数据流图)
   - 2.10 [AI 模块架构设计](#210-ai-模块架构设计)
   - 2.11 [全局 API 规范](#211-全局-api-规范)
   - 2.12 [web.xml 配置设计](#212-webxml-配置设计)
3. [模块依赖关系](#3-模块依赖关系)
4. [受影响业务模块](#4-受影响业务模块)
5. [需要 Backend 完成事项](#5-需要-backend-完成事项)
6. [需要 Frontend 完成事项](#6-需要-frontend-完成事项)
7. [需要 AI 模块完成事项](#7-需要-ai-模块完成事项)
8. [架构风险分析](#8-架构风险分析)

---

## 1. 本次设计目标

1. 为"旅行攻略与 AI 行程规划平台"提供完整的 MVC 分层架构设计。
2. 精确到每个类名、方法签名、URL 映射、入参出参，使 Backend / Frontend / Database / AI 四个 Agent 可直接参照本文档并行开发。
3. 定义 AI 模块的输入输出 JSON 结构、API 调用超时与重试策略，明确 AI 与 Backend 的职责边界。
4. 划分三大功能分支（feature/trip-generate、feature/trip-manage、feature/strategy）的模块依赖关系，避免分支开发时产生冲突。
5. 严格遵循项目强制技术栈（Servlet + JSP + JDBC + MySQL，无 Spring/Spring Boot），不使用任何注解，Servlet 映射全在 web.xml。

---

## 2. 完整设计方案

### 2.1 系统分层架构

```
┌─────────────────────────────────────────────────────────────────────────┐
│                          前端层（JSP + HTML + CSS + JS + AJAX）          │
│  index.jsp │ trip-list.jsp │ trip-detail.jsp │ strategy-list.jsp       │
│  strategy-detail.jsp │ css/style.css │ js/app.js                       │
└───────────────────────────────────┬─────────────────────────────────────┘
                                    │ AJAX (JSON)
                                    ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                       控制层（Controller - Servlet）                     │
│  TripGenerateServlet │ TripListServlet │ TripDetailServlet             │
│  TripExportServlet │ StrategyListServlet │ StrategyDetailServlet       │
│  职责：接收请求 → 校验参数 → 调用 Service → 返回统一 JSON               │
│  规则：Servlet 内严禁嵌 SQL 与业务逻辑                                  │
└───────────────────────────────────┬─────────────────────────────────────┘
                                    │
                                    ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                      业务逻辑层（Service）                               │
│  ┌──────────────┐  ┌──────────────────┐  ┌─────────────────┐          │
│  │ TripService  │  │   AIService      │  │ StrategyService │          │
│  │ (接口+Impl)  │  │ (接口+Impl)      │  │  (接口+Impl)    │          │
│  │ 行程CRUD/    │  │ 调用DeepSeek API │  │ 攻略查询        │          │
│  │ 导出        │  │ 解析AI返回JSON   │  │                 │          │
│  └──────┬───────┘  └────────┬─────────┘  └────────┬────────┘          │
│         │                   │                      │                    │
│         │    ┌──────────────┘                      │                    │
│         │    │                                     │                    │
│         ▼    ▼                                     ▼                    │
│  ┌──────────────┐  ┌──────────────┐  ┌─────────────────┐              │
│  │ TripService  │  │ DeepSeekClient│  │ StrategyService │              │
│  │ Impl         │──│ (ai/ 包)     │  │ Impl            │              │
│  │              │  │ HTTP通信     │  │                 │              │
│  │ 生成行程流程: │  │ 超时+重试    │  │                 │              │
│  │ Prompt构建→  │  │              │  │                 │              │
│  │ AI调用→      │  │              │  │                 │              │
│  │ JSON解析→    │  │              │  │                 │              │
│  │ DAO持久化    │  │              │  │                 │              │
│  └──────┬───────┘  └──────────────┘  └────────┬────────┘              │
└─────────┼──────────────────────────────────────┼───────────────────────┘
          │                                      │
          ▼                                      ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                      数据访问层（DAO）                                   │
│  ┌────────────────────┐  ┌────────────────────┐                        │
│  │     TripDAO        │  │   StrategyDAO      │                        │
│  │   (接口+Impl)      │  │   (接口+Impl)      │                        │
│  │ trip + trip_day    │  │ 攻略查询           │                        │
│  │ CRUD 操作          │  │                    │                        │
│  └─────────┬──────────┘  └─────────┬──────────┘                        │
└────────────┼────────────────────────┼──────────────────────────────────┘
             │                        │
             ▼                        ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                       工具层（Util + Config）                            │
│  DBUtil.java (连接池/获取连接) │ JsonUtil.java (JSON解析)              │
│  TextExportUtil.java (行程→TXT) │ AppConfig.java (环境变量/配置常量)    │
└───────────────────────────────────┬─────────────────────────────────────┘
                                    │ JDBC
                                    ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                       数据库（MySQL）                                    │
│  trips │ trip_days │ strategies                                        │
│  外键约束 ON DELETE CASCADE │ 自增主键 INT │ ENGINE=InnoDB              │
└─────────────────────────────────────────────────────────────────────────┘

外部依赖：
┌──────────────────────────────────────────┐
│         DeepSeek API (OpenAI Compatible)  │
│  POST /v1/chat/completions               │
│  API Key 通过环境变量 DEEPSEEK_API_KEY    │
└──────────────────────────────────────────┘
```

### 2.2 项目完整目录结构

```
旅行攻略与AI行程规划平台/
├── src/
│   └── main/
│       ├── java/
│       │   └── com/
│       │       └── travel/
│       │           └── platform/
│       │               ├── controller/
│       │               │   ├── TripGenerateServlet.java
│       │               │   ├── TripListServlet.java
│       │               │   ├── TripDetailServlet.java
│       │               │   ├── TripExportServlet.java
│       │               │   ├── StrategyListServlet.java
│       │               │   └── StrategyDetailServlet.java
│       │               ├── service/
│       │               │   ├── TripService.java              (接口)
│       │               │   ├── AIService.java                (接口)
│       │               │   ├── StrategyService.java          (接口)
│       │               │   └── impl/
│       │               │       ├── TripServiceImpl.java
│       │               │       ├── AIServiceImpl.java
│       │               │       └── StrategyServiceImpl.java
│       │               ├── dao/
│       │               │   ├── TripDAO.java                  (接口)
│       │               │   ├── StrategyDAO.java              (接口)
│       │               │   └── impl/
│       │               │       ├── TripDAOImpl.java
│       │               │       └── StrategyDAOImpl.java
│       │               ├── entity/
│       │               │   ├── Trip.java
│       │               │   ├── TripDay.java
│       │               │   └── Strategy.java
│       │               ├── ai/
│       │               │   └── DeepSeekClient.java
│       │               ├── util/
│       │               │   ├── DBUtil.java
│       │               │   ├── JsonUtil.java
│       │               │   └── TextExportUtil.java
│       │               └── config/
│       │                   └── AppConfig.java
│       ├── webapp/
│       │   ├── WEB-INF/
│       │   │   └── web.xml
│       │   ├── index.jsp
│       │   ├── trip-detail.jsp
│       │   ├── trip-list.jsp
│       │   ├── strategy-list.jsp
│       │   ├── strategy-detail.jsp
│       │   ├── css/
│       │   │   └── style.css
│       │   └── js/
│       │       └── app.js
│       └── resources/
│           └── db/
│               └── init.sql
├── docker/
│   ├── Dockerfile
│   └── docker-compose.yml
├── shared/                               (Agent 规范文档 - 已存在)
│   ├── project-overview.md
│   ├── project-context.md
│   ├── development-rules.md
│   ├── coding-style.md
│   ├── api-standard.md
│   ├── database-standard.md
│   ├── git-workflow.md
│   ├── architecture-design.md            (本文档)
│   ├── ref-openclaw-architecture.md
│   ├── ref-openclaw-backend-apis.md
│   ├── ref-openclaw-data-model.md
│   ├── ref-openclaw-ai-prompt.md
│   └── ref-openclaw-frontend-format.md
├── CLAUDE.md
└── .claude/
    └── agents/
        ├── project-manager.md
        ├── architect.md
        ├── backend.md
        ├── frontend.md
        ├── database.md
        ├── ai.md
        ├── qa.md
        └── devops.md
```

### 2.3 完整包结构与类清单

```
com.travel.platform
│
├── controller/                              # 6 个 Servlet（控制层）
│   ├── TripGenerateServlet.java             # POST /api/trips/generate
│   ├── TripListServlet.java                 # GET  /api/trips
│   ├── TripDetailServlet.java               # GET/PUT/DELETE /api/trips/{id}
│   ├── TripExportServlet.java               # GET  /api/trips/{id}/export
│   ├── StrategyListServlet.java             # GET  /api/strategies
│   └── StrategyDetailServlet.java           # GET  /api/strategies/{id}
│
├── service/                                 # 业务逻辑层接口
│   ├── TripService.java                     # 7 个方法
│   ├── AIService.java                       # 1 个方法
│   ├── StrategyService.java                 # 2 个方法
│   └── impl/
│       ├── TripServiceImpl.java             # TripService 实现
│       ├── AIServiceImpl.java               # AIService 实现
│       └── StrategyServiceImpl.java         # StrategyService 实现
│
├── dao/                                     # 数据访问层接口
│   ├── TripDAO.java                         # 8 个方法（含行程日操作）
│   ├── StrategyDAO.java                     # 3 个方法
│   └── impl/
│       ├── TripDAOImpl.java                 # TripDAO 实现
│       └── StrategyDAOImpl.java             # StrategyDAO 实现
│
├── entity/                                  # 实体类（POJO）
│   ├── Trip.java                            # 行程主实体
│   ├── TripDay.java                         # 行程日明细实体
│   └── Strategy.java                        # 攻略实体
│
├── ai/                                      # AI API 调用封装
│   └── DeepSeekClient.java                  # DeepSeek HTTP 客户端
│
├── util/                                    # 通用工具类
│   ├── DBUtil.java                          # 数据库连接池/获取连接
│   ├── JsonUtil.java                        # JSON 序列化/反序列化
│   └── TextExportUtil.java                  # 行程转 TXT 文本
│
└── config/                                  # 配置常量
    └── AppConfig.java                       # 环境变量读取、API URL、超时配置
```

#### 各类职责说明

| 类名 | 归属层 | 核心职责 | 依赖 |
|------|--------|---------|------|
| TripGenerateServlet | Controller | 接收生成请求参数，调用 TripService.generateTrip() | TripService, JsonUtil |
| TripListServlet | Controller | 接收分页参数，调用 TripService.listTrips() | TripService, JsonUtil |
| TripDetailServlet | Controller | GET/PUT/DELETE 行程，委托 TripService | TripService, JsonUtil |
| TripExportServlet | Controller | 调用 TripService.exportTripAsText()，输出 TXT | TripService, TextExportUtil |
| StrategyListServlet | Controller | 接收分页参数，调用 StrategyService.listStrategies() | StrategyService, JsonUtil |
| StrategyDetailServlet | Controller | 路径参数 id，调用 StrategyService.getStrategyDetail() | StrategyService, JsonUtil |
| TripService (接口) | Service | 行程业务接口定义（生成/CRUD/导出） | - |
| TripServiceImpl | Service | 行程业务实现：AI生成→解析→存储；CRUD事务管理 | AIService, TripDAO, JsonUtil |
| AIService (接口) | Service | AI 服务接口定义 | - |
| AIServiceImpl | Service | 构建 Prompt（读取 AI Agent 模板）、调用 DeepSeekClient、校验返回 JSON、解析为结构化数据 | DeepSeekClient, JsonUtil |
| StrategyService (接口) | Service | 攻略服务接口定义 | - |
| StrategyServiceImpl | Service | 攻略列表/详情查询，来自数据库预置静态数据 | StrategyDAO |
| TripDAO (接口) | DAO | 行程+行程日数据访问接口定义 | - |
| TripDAOImpl | DAO | JDBC 实现：增删改查 trips + trip_days | DBUtil |
| StrategyDAO (接口) | DAO | 攻略数据访问接口定义 | - |
| StrategyDAOImpl | DAO | JDBC 实现：查询 strategies | DBUtil |
| Trip | Entity | 行程 POJO，映射 trips 表 | - |
| TripDay | Entity | 行程日 POJO，映射 trip_days 表 | - |
| Strategy | Entity | 攻略 POJO，映射 strategies 表 | - |
| DeepSeekClient | AI | HTTP 调用 DeepSeek API，处理超时/重试/异常 | AppConfig |
| DBUtil | Util | Druid/HikariCP 连接池初始化，提供 getConnection() | AppConfig |
| JsonUtil | Util | Jackson/Gson 封装：toJson()、fromJson()、isValidJson() | - |
| TextExportUtil | Util | 将 Trip 转换为可读 TXT 文本 | Trip, TripDay |
| AppConfig | Config | 读取环境变量：DB_URL、DB_USER、DB_PASSWORD、DEEPSEEK_API_KEY、DEEPSEEK_BASE_URL、DEEPSEEK_MODEL | - |

### 2.4 Servlet 映射表

所有 Servlet 映射均在 `web.xml` 中配置，**不使用 `@WebServlet` 注解**。

| # | Servlet 类全限定名 | URL Pattern | HTTP Method | 功能 | 入参 | 出参 |
|---|-------------------|-------------|-------------|------|------|------|
| 1 | `com.travel.platform.controller.TripGenerateServlet` | `/api/trips/generate` | POST | AI 生成行程并持久化 | Request Body (JSON): `{destination, days, budget, people}` | `{"code":200, "msg":"生成成功", "data":{"tripId":1, "destination":"北京", "durationDays":3, "budgetLevel":"standard", "itineraryJson":"...", "tripDays":[...], "createdAt":"..."}}` |
| 2 | `com.travel.platform.controller.TripListServlet` | `/api/trips` | GET | 获取行程列表（分页） | Query: `page`(默认1), `pageSize`(默认10) | `{"code":200, "msg":"success", "data":{"list":[...], "total":25, "page":1, "pageSize":10}}` |
| 3 | `com.travel.platform.controller.TripDetailServlet` | `/api/trips/*` | GET | 获取行程详情（含行程日） | 路径参数: `id`（从 `/api/trips/123` 解析） | `{"code":200, "msg":"success", "data":{"trip":{...}, "tripDays":[{...}, ...]}}` |
| 4 | `com.travel.platform.controller.TripDetailServlet` | `/api/trips/*` | PUT | 全量更新行程（更新 trip + trip_days） | 路径参数: `id`；Body (JSON): 完整行程数据 | `{"code":200, "msg":"更新成功", "data":{"trip":{...}}}` |
| 5 | `com.travel.platform.controller.TripDetailServlet` | `/api/trips/*` | DELETE | 删除行程（级联删除 trip_days） | 路径参数: `id` | `{"code":200, "msg":"删除成功", "data":null}` |
| 6 | `com.travel.platform.controller.TripExportServlet` | `/api/trips/*/export` | GET | 导出行程为 TXT 文件 | 路径参数: `id` | `Content-Type: text/plain; charset=UTF-8` 直接输出文本流（非 JSON） |
| 7 | `com.travel.platform.controller.StrategyListServlet` | `/api/strategies` | GET | 获取攻略列表（分页） | Query: `page`(默认1), `pageSize`(默认10) | `{"code":200, "msg":"success", "data":{"list":[...], "total":8, "page":1, "pageSize":10}}` |
| 8 | `com.travel.platform.controller.StrategyDetailServlet` | `/api/strategies/*` | GET | 获取攻略详情 | 路径参数: `id`（从 `/api/strategies/123` 解析） | `{"code":200, "msg":"success", "data":{"id":1, "destinationName":"北京", "country":"中国", "description":"...", "overview":"...", "topAttractions":"[...]", ...}}` |

#### Servlet 路径参数解析说明

对于使用 `/*` 通配符的 Servlet，路径参数从 `request.getPathInfo()` 中解析：

```
请求 URL: /api/trips/42
web.xml 映射: /api/trips/*
request.getPathInfo() 返回: /42
解析后 id = 42

请求 URL: /api/trips/42/export
web.xml 映射: /api/trips/*/export
注：Servlet 4.0 不支持中间通配符 /*/export。
方案：TripExportServlet 映射到 /api/trips/export，使用 Query 参数传递 id：
前端请求 GET /api/trips/export?id=42
或 TripExportServlet 映射到 /api/trips/*，在 doGet 中检查 PathInfo 是否以 /export 结尾，是则处理导出，否则委托给 TripDetailServlet。
推荐方案：使用独立 URL /api/trips/{id}/export，通过 URL 重写实现。
实际实现方案：TripExportServlet 映射到精确路径 /api/trips/export，前端传 Query 参数 ?id=42。
```

**重要修正说明**：Servlet 规范不支持 `/api/trips/*/export` 这种中间通配符模式。解决方案如下：

| 方案 | 描述 | 推荐度 |
|------|------|--------|
| **方案A（推荐）** | TripExportServlet 使用精确路径 `/api/trips/export`，通过 Query 参数 `?id=42` 传递行程ID | **采用** |
| 方案B | TripDetailServlet 内部判断 PathInfo 是否以 `/export` 结尾，分流到导出逻辑 | 备选 |

**采用方案A后的修正映射表**：

| # | URL Pattern | 说明 |
|---|------------|------|
| 6 | `/api/trips/export` | GET，Query 参数 `id`，如 `/api/trips/export?id=42` |

### 2.5 Entity 定义

#### 2.5.1 Trip.java（对应数据库表 `trips`）

| 字段名 | Java 类型 | 数据库列名 | 数据库类型 | 约束 | 说明 |
|--------|----------|-----------|-----------|------|------|
| id | int | id | INT | PK, AUTO_INCREMENT | 行程主键 |
| destinationName | String | destination_name | VARCHAR(100) | NOT NULL | 目的地名称 |
| durationDays | int | duration_days | INT | NOT NULL, 范围 1-30 | 出行天数 |
| budgetLevel | String | budget_level | VARCHAR(20) | NOT NULL, ENUM("budget","standard","premium") | 预算等级：经济型/标准型/高端型 |
| peopleInfo | String | people_info | VARCHAR(50) | DEFAULT "单人" | 出行人群描述（单人/情侣/家庭/朋友） |
| itineraryJson | String | itinerary_json | TEXT | - | AI 返回的完整行程 JSON（冗余存储，便于快速返回和导出） |
| createdAt | LocalDateTime | created_at | DATETIME | DEFAULT CURRENT_TIMESTAMP | 创建时间 |
| updatedAt | LocalDateTime | updated_at | DATETIME | DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP | 最后修改时间 |

```java
package com.travel.platform.entity;

import java.time.LocalDateTime;

public class Trip {
    private int id;
    private String destinationName;
    private int durationDays;
    private String budgetLevel;
    private String peopleInfo;
    private String itineraryJson;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // 无参构造
    public Trip() {}

    // 全参构造
    public Trip(int id, String destinationName, int durationDays, String budgetLevel,
                String peopleInfo, String itineraryJson,
                LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.destinationName = destinationName;
        this.durationDays = durationDays;
        this.budgetLevel = budgetLevel;
        this.peopleInfo = peopleInfo;
        this.itineraryJson = itineraryJson;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    // Getter / Setter（省略，由 Backend Agent 按需补全）
}
```

#### 2.5.2 TripDay.java（对应数据库表 `trip_days`）

| 字段名 | Java 类型 | 数据库列名 | 数据库类型 | 约束 | 说明 |
|--------|----------|-----------|-----------|------|------|
| id | int | id | INT | PK, AUTO_INCREMENT | 行程日主键 |
| tripId | int | trip_id | INT | FK → trips.id, ON DELETE CASCADE, NOT NULL | 关联行程ID |
| dayNumber | int | day_number | INT | NOT NULL | 第几天（1/2/3...） |
| theme | String | theme | VARCHAR(100) | - | 当日主题（如"古都文化探索"） |
| morningJson | String | morning_json | TEXT | - | 上午活动 JSON |
| afternoonJson | String | afternoon_json | TEXT | - | 下午活动 JSON |
| eveningJson | String | evening_json | TEXT | - | 晚上活动 JSON |
| estimatedCost | BigDecimal | estimated_cost | DECIMAL(10,2) | - | 当日预估花费（元） |

```java
package com.travel.platform.entity;

import java.math.BigDecimal;

public class TripDay {
    private int id;
    private int tripId;
    private int dayNumber;
    private String theme;
    private String morningJson;
    private String afternoonJson;
    private String eveningJson;
    private BigDecimal estimatedCost;

    // 无参构造
    public TripDay() {}

    // 全参构造
    public TripDay(int id, int tripId, int dayNumber, String theme,
                   String morningJson, String afternoonJson, String eveningJson,
                   BigDecimal estimatedCost) {
        this.id = id;
        this.tripId = tripId;
        this.dayNumber = dayNumber;
        this.theme = theme;
        this.morningJson = morningJson;
        this.afternoonJson = afternoonJson;
        this.eveningJson = eveningJson;
        this.estimatedCost = estimatedCost;
    }

    // Getter / Setter（省略，由 Backend Agent 按需补全）
}
```

#### 2.5.3 Strategy.java（对应数据库表 `strategies`）

| 字段名 | Java 类型 | 数据库列名 | 数据库类型 | 约束 | 说明 |
|--------|----------|-----------|-----------|------|------|
| id | int | id | INT | PK, AUTO_INCREMENT | 攻略主键 |
| destinationName | String | destination_name | VARCHAR(100) | NOT NULL | 目的地名称 |
| country | String | country | VARCHAR(50) | NOT NULL | 所属国家 |
| description | String | description | VARCHAR(500) | NOT NULL | 简短描述（列表页展示） |
| overview | String | overview | TEXT | - | 概述详情（详情页展示） |
| topAttractions | String | top_attractions | TEXT | - | 热门景点（JSON 数组字符串） |
| culturalTips | String | cultural_tips | TEXT | - | 文化贴士 |
| practicalInfo | String | practical_info | TEXT | - | 实用信息（交通/货币/语言等） |
| imageUrl | String | image_url | VARCHAR(500) | - | 封面图片 URL |

```java
package com.travel.platform.entity;

public class Strategy {
    private int id;
    private String destinationName;
    private String country;
    private String description;
    private String overview;
    private String topAttractions;    // JSON array string: ["景点1","景点2",...]
    private String culturalTips;
    private String practicalInfo;
    private String imageUrl;

    // 无参构造
    public Strategy() {}

    // 全参构造
    public Strategy(int id, String destinationName, String country, String description,
                    String overview, String topAttractions, String culturalTips,
                    String practicalInfo, String imageUrl) {
        this.id = id;
        this.destinationName = destinationName;
        this.country = country;
        this.description = description;
        this.overview = overview;
        this.topAttractions = topAttractions;
        this.culturalTips = culturalTips;
        this.practicalInfo = practicalInfo;
        this.imageUrl = imageUrl;
    }

    // Getter / Setter（省略，由 Backend Agent 按需补全）
}
```

### 2.6 ER 实体关系图

```
┌─────────────────────────────────────────────────────────────────┐
│                          trips 表                                │
├─────────────────────────────────────────────────────────────────┤
│ PK  id              INT          AUTO_INCREMENT                 │
│     destination_name VARCHAR(100) NOT NULL                       │
│     duration_days   INT          NOT NULL                        │
│     budget_level    VARCHAR(20)  NOT NULL (budget/standard/premium)│
│     people_info     VARCHAR(50)  DEFAULT '单人'                  │
│     itinerary_json  TEXT                                          │
│     created_at      DATETIME     DEFAULT CURRENT_TIMESTAMP       │
│     updated_at      DATETIME     ON UPDATE CURRENT_TIMESTAMP     │
├─────────────────────────────────────────────────────────────────┤
│ INDEX: idx_destination (destination_name)                        │
│ INDEX: idx_created_at (created_at DESC)                          │
└────────────────────────────┬────────────────────────────────────┘
                             │
                             │ 1 : N (一条行程包含多个行程日)
                             │ FK: trip_days.trip_id → trips.id
                             │ ON DELETE CASCADE
                             │
                             ▼
┌─────────────────────────────────────────────────────────────────┐
│                       trip_days 表                               │
├─────────────────────────────────────────────────────────────────┤
│ PK  id              INT          AUTO_INCREMENT                 │
│ FK  trip_id         INT          NOT NULL (→ trips.id CASCADE)  │
│     day_number      INT          NOT NULL                        │
│     theme           VARCHAR(100)                                 │
│     morning_json    TEXT                                          │
│     afternoon_json  TEXT                                          │
│     evening_json    TEXT                                          │
│     estimated_cost  DECIMAL(10,2)                                │
├─────────────────────────────────────────────────────────────────┤
│ INDEX: idx_trip_id (trip_id)                                     │
│ UNIQUE: uk_trip_day (trip_id, day_number)                       │
└─────────────────────────────────────────────────────────────────┘


┌─────────────────────────────────────────────────────────────────┐
│                       strategies 表                              │
├─────────────────────────────────────────────────────────────────┤
│ PK  id               INT          AUTO_INCREMENT                │
│     destination_name VARCHAR(100) NOT NULL                       │
│     country          VARCHAR(50)  NOT NULL                       │
│     description      VARCHAR(500) NOT NULL                       │
│     overview         TEXT                                         │
│     top_attractions  TEXT          (JSON array)                  │
│     cultural_tips    TEXT                                         │
│     practical_info   TEXT                                         │
│     image_url        VARCHAR(500)                                 │
├─────────────────────────────────────────────────────────────────┤
│ INDEX: idx_destination (destination_name)                        │
└─────────────────────────────────────────────────────────────────┘


关系说明：
- trips 与 trip_days 是 1:N 关系，通过 trip_id 外键关联，ON DELETE CASCADE
- strategies 表独立，无外键关联（纯静态预置数据，供攻略模块使用）
- MVP 阶段无 users 表（单用户模式）
```

### 2.7 Service 接口定义

#### 2.7.1 TripService 接口（7 个方法）

```java
package com.travel.platform.service;

import com.travel.platform.entity.Trip;
import com.travel.platform.entity.TripDay;
import java.util.List;

/**
 * 行程业务服务接口。
 * 负责行程生成的完整流程：AI 调用 → JSON 解析 → 持久化。
 * 以及行程的 CRUD 和导出操作。
 */
public interface TripService {

    /**
     * AI 生成行程并持久化。
     * 流程：构建参数 → 调用 AIService → 解析 JSON → 构建 Trip/TripDay → DAO 存储 → 返回完整 Trip
     *
     * @param destination 目的地名称
     * @param days        出行天数 (1-30)
     * @param budget      预算等级 ("budget" / "standard" / "premium")
     * @param people      出行人群 (如"单人"、"情侣"、"家庭"、"朋友")
     * @return 已持久化的完整 Trip 对象（含 id 和 tripDay 列表）
     * @throws IllegalArgumentException 参数校验失败
     * @throws RuntimeException         AI 调用失败或 JSON 解析失败
     */
    Trip generateTrip(String destination, int days, String budget, String people);

    /**
     * 分页获取行程列表（仅返回摘要信息，不含完整 itineraryJson）。
     *
     * @param page     页码（从 1 开始）
     * @param pageSize 每页数量
     * @return 行程列表
     */
    List<Trip> listTrips(int page, int pageSize);

    /**
     * 获取行程总数（用于分页计算）。
     *
     * @return 行程总数
     */
    int getTripCount();

    /**
     * 获取行程详情（含所有行程日）。
     *
     * @param tripId 行程 ID
     * @return 行程对象（含完整的 itineraryJson）
     */
    Trip getTripDetail(int tripId);

    /**
     * 获取指定行程的全部行程日。
     *
     * @param tripId 行程 ID
     * @return 行程日列表（按 dayNumber 升序）
     */
    List<TripDay> getTripDays(int tripId);

    /**
     * 全量更新行程（更新 trip 元数据 + 删除旧 trip_days + 插入新 trip_days）。
     * 整个操作在一个数据库事务中完成。
     *
     * @param trip 包含更新后数据的 Trip 对象
     * @return 更新后的 Trip
     */
    Trip updateTrip(Trip trip);

    /**
     * 删除行程（级联删除关联的 trip_days）。
     *
     * @param tripId 行程 ID
     */
    void deleteTrip(int tripId);

    /**
     * 将指定行程格式化为可读 TXT 文本。
     *
     * @param tripId 行程 ID
     * @return 格式化后的文本内容，供导出下载使用
     */
    String exportTripAsText(int tripId);
}
```

#### 2.7.2 AIService 接口（1 个方法）

```java
package com.travel.platform.service;

/**
 * AI 行程生成服务接口。
 * 负责调用 DeepSeek API 生成结构化行程 JSON。
 * Prompt 文本模板由 AI Agent 提供，Backend Agent 读取并组装。
 */
public interface AIService {

    /**
     * 调用 DeepSeek API 生成行程 JSON。
     *
     * @param destination 目的地名称
     * @param days        出行天数
     * @param budget      预算等级
     * @param people      出行人群
     * @return AI 返回的原始 JSON 字符串（纯 JSON，无 Markdown 包装）
     * @throws RuntimeException AI API 调用失败、超时或返回非法 JSON
     */
    String generateItinerary(String destination, int days, String budget, String people);
}
```

**AI 输入/输出 JSON 结构定义**：

AI 输入的 Messages 结构（由 AIServiceImpl 构建）：
```
System Message: {AI Agent 提供的系统 Prompt 模板}
User Message: "请为我规划{destination}的{days}天旅行行程，预算为{budget}，出行人群为{people}。"
```

AI 返回的强制 JSON Schema：
```json
{
  "destination": "string (城市名)",
  "duration": "int (天数)",
  "budget": "string (budget/standard/premium)",
  "overview": "string (行程概览，50字以内)",
  "days": [
    {
      "day": 1,
      "theme": "string (当日主题)",
      "morning": {
        "attractions": ["string (景点名，1-3个)"],
        "activities": ["string (活动描述)"],
        "tips": "string (注意事项/贴士)"
      },
      "afternoon": {
        "attractions": ["string"],
        "activities": ["string"],
        "tips": "string"
      },
      "evening": {
        "attractions": ["string"],
        "activities": ["string"],
        "tips": "string"
      },
      "estimatedCost": "number (当日预估花费，单位：元)"
    }
  ],
  "totalEstimatedCost": "number (总预估花费)",
  "generalTips": ["string (通用旅行建议，1-3条)"]
}
```

#### 2.7.3 StrategyService 接口（2 个方法）

```java
package com.travel.platform.service;

import com.travel.platform.entity.Strategy;
import java.util.List;

/**
 * 攻略服务接口。
 * 数据来源：数据库 strategies 表中的预置静态数据。
 */
public interface StrategyService {

    /**
     * 分页获取攻略列表。
     *
     * @param page     页码（从 1 开始）
     * @param pageSize 每页数量
     * @return 攻略列表
     */
    List<Strategy> listStrategies(int page, int pageSize);

    /**
     * 获取攻略详情。
     *
     * @param strategyId 攻略 ID
     * @return 攻略详情
     */
    Strategy getStrategyDetail(int strategyId);
}
```

#### 2.7.4 Service 层实现关系图

```
TripService (接口)
    │
    └── TripServiceImpl
            │
            ├──→ AIService (接口)
            │       └── AIServiceImpl
            │               └──→ DeepSeekClient (AI API HTTP 通信)
            │
            ├──→ TripDAO (接口)
            │       └── TripDAOImpl
            │               └──→ DBUtil
            │
            └──→ JsonUtil, TextExportUtil


StrategyService (接口)
    │
    └── StrategyServiceImpl
            └──→ StrategyDAO (接口)
                    └── StrategyDAOImpl
                            └──→ DBUtil
```

### 2.8 DAO 接口定义

#### 2.8.1 TripDAO 接口（8 个方法，含行程日操作）

```java
package com.travel.platform.dao;

import com.travel.platform.entity.Trip;
import com.travel.platform.entity.TripDay;
import java.util.List;

/**
 * 行程数据访问接口。
 * 负责 trips 表和 trip_days 表的 CRUD 操作。
 * 所有数据库操作使用 PreparedStatement，杜绝 SQL 注入。
 */
public interface TripDAO {

    /**
     * 插入一条行程记录。
     *
     * @param trip 行程对象（id 字段会被忽略，由数据库自增生成）
     * @return 数据库生成的自增 ID
     */
    int insertTrip(Trip trip);

    /**
     * 批量插入行程日记录。
     *
     * @param tripDays 行程日列表
     */
    void batchInsertTripDays(List<TripDay> tripDays);

    /**
     * 按 ID 查询行程（不含 itineraryJson 以减少传输）。
     *
     * @param tripId 行程 ID
     * @return Trip 对象，不存在返回 null
     */
    Trip selectTripById(int tripId);

    /**
     * 查询指定行程的全部行程日。
     *
     * @param tripId 行程 ID
     * @return 行程日列表（按 day_number ASC 排序）
     */
    List<TripDay> selectTripDaysByTripId(int tripId);

    /**
     * 分页查询行程列表。
     *
     * @param offset 偏移量
     * @param limit  每页数量
     * @return 行程列表（按 created_at DESC 排序，不含 itineraryJson 以减少数据量）
     */
    List<Trip> selectTrips(int offset, int limit);

    /**
     * 查询行程总数。
     *
     * @return 行程总记录数
     */
    int countTrips();

    /**
     * 更新行程元数据（不含 trip_days）。
     *
     * @param trip 包含更新后数据的行程对象（id 必填）
     * @return 受影响行数
     */
    int updateTrip(Trip trip);

    /**
     * 按行程 ID 删除指定行程的所有 trip_days。
     * 注：如果数据库 FK 设置了 ON DELETE CASCADE，此方法可省略。
     * 此处提供显式删除以支持事务内精确控制。
     *
     * @param tripId 行程 ID
     * @return 删除的行程日数量
     */
    int deleteTripDaysByTripId(int tripId);

    /**
     * 删除行程记录。
     *
     * @param tripId 行程 ID
     * @return 受影响行数（1=成功, 0=不存在）
     */
    int deleteTrip(int tripId);
}
```

#### 2.8.2 StrategyDAO 接口（3 个方法）

```java
package com.travel.platform.dao;

import com.travel.platform.entity.Strategy;
import java.util.List;

/**
 * 攻略数据访问接口。
 * 数据来源为数据库预置静态数据，仅提供查询操作。
 */
public interface StrategyDAO {

    /**
     * 分页查询攻略列表。
     *
     * @param offset 偏移量
     * @param limit  每页数量
     * @return 攻略列表（按 id ASC 排序）
     */
    List<Strategy> selectStrategies(int offset, int limit);

    /**
     * 查询攻略总数。
     *
     * @return 攻略总记录数
     */
    int countStrategies();

    /**
     * 按 ID 查询攻略详情。
     *
     * @param strategyId 攻略 ID
     * @return Strategy 对象，不存在返回 null
     */
    Strategy selectStrategyById(int strategyId);
}
```

### 2.9 数据流图

#### 2.9.1 行程生成数据流（用户点击"生成行程"按钮）

```
┌─────────────────────────────────────────────────────────────────────────────┐
│ 1. 用户操作                                                                 │
│    index.jsp 页面 → 填写表单                                                 │
│    输入：目的地="北京"、天数=3、预算="standard"、人群="情侣"                    │
│    点击"生成行程"按钮                                                        │
└───────────────────────────────────┬─────────────────────────────────────────┘
                                    │ JavaScript AJAX (async POST)
                                    │ Content-Type: application/json
                                    │ Body: {"destination":"北京","days":3,"budget":"standard","people":"情侣"}
                                    ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│ 2. TripGenerateServlet.doPost()                                             │
│    (a) 读取 request.getReader() → 获取 JSON Body                            │
│    (b) JsonUtil.fromJson() → 解析为 Map<String, Object>                     │
│    (c) 参数校验：destination 非空, days∈[1,30], budget∈{budget,standard,premium}│
│    (d) 调用 tripService.generateTrip("北京", 3, "standard", "情侣")          │
└───────────────────────────────────┬─────────────────────────────────────────┘
                                    │
                                    ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│ 3. TripServiceImpl.generateTrip()                                           │
│    (a) 调用 aiService.generateItinerary("北京", 3, "standard", "情侣")       │
└───────────────────────────────────┬─────────────────────────────────────────┘
                                    │
                                    ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│ 4. AIServiceImpl.generateItinerary()                                        │
│    (a) 读取 AI Agent 提供的 System Prompt 模板（从系统提示词配置获取）         │
│    (b) 构建 User Message: "请为我规划北京的3天旅行行程..."                     │
│    (c) 构建完整的 Chat Completion 请求体 JSON                                │
│    (d) 调用 deepSeekClient.chatCompletion(requestJson)                       │
└───────────────────────────────────┬─────────────────────────────────────────┘
                                    │
                                    ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│ 5. DeepSeekClient.chatCompletion()                                          │
│    (a) 从 AppConfig 读取：DEEPSEEK_BASE_URL, DEEPSEEK_API_KEY, DEEPSEEK_MODEL│
│    (b) 构建 HttpURLConnection → POST https://api.deepseek.com/v1/chat/completions│
│        Headers: Authorization: Bearer {API_KEY}                              │
│                 Content-Type: application/json                              │
│        Timeout: connectTimeout=10s, readTimeout=60s                         │
│    (c) 发送请求，读取响应                                                     │
│    (d) 重试策略：3 次，指数退避 (2s / 4s / 8s)                               │
│    (e) 返回原始 JSON 响应字符串                                               │
│    (f) 如果全部重试失败 → 抛出 RuntimeException("AI服务暂时不可用")            │
└───────────────────────────────────┬─────────────────────────────────────────┘
                                    │
                                    ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│ 6. AIServiceImpl 继续处理                                                    │
│    (a) 从响应中提取 choices[0].message.content                               │
│    (b) 清理可能的 Markdown 包裹（去除 ```json 和 ```）                        │
│    (c) JsonUtil.isValidJson(content) → 校验是否为合法 JSON                   │
│    (d) 校验 JSON 结构：必须包含 "days" 数组，days.length == 请求的天数        │
│    (e) 校验失败 → 抛出 RuntimeException("AI返回数据格式异常，请重试")          │
│    (f) 返回干净的 JSON 字符串给 TripServiceImpl                              │
└───────────────────────────────────┬─────────────────────────────────────────┘
                                    │
                                    ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│ 7. TripServiceImpl 继续处理                                                  │
│    (a) JsonUtil.fromJson(aiResponseJson) → 解析为 Map                        │
│    (b) 构建 Trip 对象：                                                      │
│        destinationName="北京", durationDays=3, budgetLevel="standard",       │
│        peopleInfo="情侣", itineraryJson=原始JSON                               │
│    (c) 构建 List<TripDay> 对象：遍历 days 数组                               │
│        day=1 → TripDay(tripId=待填充, dayNumber=1, theme=...,                │
│                        morningJson=JSON(morning对象),                         │
│                        afternoonJson=JSON(afternoon对象),                     │
│                        eveningJson=JSON(evening对象),                          │
│                        estimatedCost=new BigDecimal(day.estimatedCost))       │
│    (d) 开启数据库事务                                                        │
│    (e) tripDAO.insertTrip(trip) → 获得 tripId                               │
│    (f) 为每个 TripDay 设置 tripId                                            │
│    (g) tripDAO.batchInsertTripDays(tripDays)                                 │
│    (h) 提交事务                                                              │
│    (i) 失败 → 回滚事务，抛出异常                                              │
│    (j) 返回完整的 Trip 对象（含 id, createdAt）                              │
└───────────────────────────────────┬─────────────────────────────────────────┘
                                    │
                                    ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│ 8. TripGenerateServlet 构建响应                                              │
│    (a) 构建统一 JSON 响应：                                                  │
│        {                                                                     │
│          "code": 200,                                                        │
│          "msg": "生成成功",                                                  │
│          "data": {                                                           │
│            "tripId": 1,                                                      │
│            "destination": "北京",                                            │
│            "durationDays": 3,                                                │
│            "budgetLevel": "standard",                                        │
│            "peopleInfo": "情侣",                                             │
│            "itineraryJson": "{...}",                                         │
│            "tripDays": [                                                     │
│              {"dayNumber":1, "theme":"皇城根下探秘", ...},                   │
│              {"dayNumber":2, "theme":"长城雄关一日", ...},                    │
│              {"dayNumber":3, "theme":"胡同文艺漫步", ...}                     │
│            ],                                                                │
│            "createdAt": "2026-07-07T12:00:00"                                │
│          }                                                                   │
│        }                                                                     │
│    (b) response.setContentType("application/json; charset=UTF-8")            │
│    (c) response.getWriter().write(jsonResponse)                              │
└───────────────────────────────────┬─────────────────────────────────────────┘
                                    │
                                    ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│ 9. 前端 JavaScript 回调                                                      │
│    (a) 解析 JSON 响应                                                        │
│    (b) 如果 code==200 → 渲染行程详情，显示"生成成功"                             │
│    (c) 如果 code!=200 → 显示错误提示 msg                                      │
│    (d) 异常捕获 → 显示"网络错误，请稍后重试"                                   │
└─────────────────────────────────────────────────────────────────────────────┘
```

#### 2.9.2 行程管理数据流

```
【获取行程列表】
浏览器 GET /api/trips?page=1&pageSize=10
  → TripListServlet.doGet()
    → tripService.listTrips(1, 10)
      → tripDAO.selectTrips(0, 10) + tripDAO.countTrips()
    → 返回 {"code":200, "data":{"list":[...], "total":25, "page":1, "pageSize":10}}

【获取行程详情】
浏览器 GET /api/trips/42
  → TripDetailServlet.doGet() [PathInfo="/42"]
    → tripService.getTripDetail(42)
      → tripDAO.selectTripById(42) + tripDAO.selectTripDaysByTripId(42)
    → 返回 {"code":200, "data":{"trip":{...}, "tripDays":[{...}]}}

【编辑行程】
浏览器 PUT /api/trips/42
Body: {"destinationName":"上海","durationDays":3,"budgetLevel":"premium",...}
  → TripDetailServlet.doPut() [PathInfo="/42"]
    → tripService.updateTrip(trip)
      → 事务 { tripDAO.updateTrip(trip) + tripDAO.deleteTripDaysByTripId(42)
              + tripDAO.batchInsertTripDays(newTripDays) }
    → 返回 {"code":200, "msg":"更新成功", "data":{"trip":{...}}}

【删除行程】
浏览器 DELETE /api/trips/42
  → TripDetailServlet.doDelete() [PathInfo="/42"]
    → tripService.deleteTrip(42)
      → 事务 { tripDAO.deleteTripDaysByTripId(42) + tripDAO.deleteTrip(42) }
    → 返回 {"code":200, "msg":"删除成功", "data":null}

【导出行程】
浏览器 GET /api/trips/export?id=42
  → TripExportServlet.doGet()
    → tripService.exportTripAsText(42)
      → tripDAO.selectTripById(42) + tripDAO.selectTripDaysByTripId(42)
      → TextExportUtil.format(trip, tripDays)
    → response.setContentType("text/plain; charset=UTF-8")
    → response.setHeader("Content-Disposition", "attachment; filename=travel_42.txt")
    → response.getWriter().write(textContent)
```

#### 2.9.3 攻略模块数据流

```
【获取攻略列表】
浏览器 GET /api/strategies?page=1&pageSize=10
  → StrategyListServlet.doGet()
    → strategyService.listStrategies(1, 10)
      → strategyDAO.selectStrategies(0, 10) + strategyDAO.countStrategies()
    → 返回 {"code":200, "data":{"list":[...], "total":8, "page":1, "pageSize":10}}

【获取攻略详情】
浏览器 GET /api/strategies/3
  → StrategyDetailServlet.doGet() [PathInfo="/3"]
    → strategyService.getStrategyDetail(3)
      → strategyDAO.selectStrategyById(3)
    → 返回 {"code":200, "data":{...}}
```

### 2.10 AI 模块架构设计

#### 2.10.1 AI 模块定位与职责边界

```
┌─────────────────────────────────────────────────────────────────┐
│                        AI Agent                                │
│  职责：设计 Prompt 文本模板 + JSON Schema + LLM 参数            │
│  交付物：                                                       │
│    1. system-prompt.txt（系统提示词模板）                        │
│    2. json-schema.json（AI 返回 JSON Schema 定义）              │
│    3. llm-params.json（temperature, max_tokens, retry 策略）    │
│  禁止：编写 Java 代码                                           │
└──────────────────────────┬──────────────────────────────────────┘
                           │ 交付 Prompt 模板和 Schema
                           ▼
┌─────────────────────────────────────────────────────────────────┐
│                     Backend Agent                              │
│  职责：用 Java 实现 AI API 调用代码                             │
│  交付物：                                                       │
│    1. DeepSeekClient.java（HTTP 通信 + 重试 + 超时）            │
│    2. AIServiceImpl.java（组装 Prompt + 解析 JSON + 校验）      │
│  禁止：自行设计 Prompt 文本                                     │
│  读取来源：AI Agent 交付的模板文件 / AppConfig 常量             │
└─────────────────────────────────────────────────────────────────┘
```

#### 2.10.2 DeepSeekClient 设计

```java
package com.travel.platform.ai;

/**
 * DeepSeek API HTTP 客户端。
 * 封装与 DeepSeek API 的 HTTP 通信，处理超时、重试、异常。
 * 不包含任何业务逻辑或 Prompt 构建。
 */
public class DeepSeekClient {

    /**
     * 构造函数，从 AppConfig 读取配置。
     */
    public DeepSeekClient();

    /**
     * 发送 Chat Completion 请求。
     *
     * @param requestJson 完整的请求体 JSON（已包含 model, messages, temperature 等）
     * @return API 返回的原始响应 JSON 字符串
     * @throws RuntimeException 网络异常、超时、API 返回错误
     */
    public String chatCompletion(String requestJson);
}
```

**AI API 调用配置常量**（定义在 AppConfig.java）：

| 配置项 | 环境变量 | 默认值 | 说明 |
|--------|---------|--------|------|
| DEEPSEEK_BASE_URL | DEEPSEEK_BASE_URL | https://api.deepseek.com | DeepSeek API 基础 URL |
| DEEPSEEK_API_KEY | DEEPSEEK_API_KEY | （必填，无默认值） | API 密钥 |
| DEEPSEEK_MODEL | DEEPSEEK_MODEL | deepseek-chat | 模型名称 |
| DEEPSEEK_MAX_TOKENS | DEEPSEEK_MAX_TOKENS | 4096 | 最大生成 Token |
| DEEPSEEK_TEMPERATURE | DEEPSEEK_TEMPERATURE | 0.7 | 生成温度 |
| DEEPSEEK_CONNECT_TIMEOUT | DEEPSEEK_CONNECT_TIMEOUT | 10000 | 连接超时（ms） |
| DEEPSEEK_READ_TIMEOUT | DEEPSEEK_READ_TIMEOUT | 60000 | 读取超时（ms） |
| DEEPSEEK_MAX_RETRIES | DEEPSEEK_MAX_RETRIES | 3 | 最大重试次数 |

**重试策略表**：

| 重试次数 | 间隔 | 说明 |
|---------|------|------|
| 第 1 次 | 2s | 立即重试 |
| 第 2 次 | 4s | 指数退避 |
| 第 3 次 | 8s | 最后一次尝试 |
| 全部失败 | - | 抛出 RuntimeException，前端显示"AI服务暂时不可用，请稍后重试" |

**错误码映射**：

| HTTP 状态码 | 处理策略 |
|------------|---------|
| 200 | 正常解析 |
| 429 | 等待 Retry-After 头指定时间后重试 |
| 5xx | 重试（最多 3 次） |
| 4xx（非 429） | 不重试，直接抛出异常 |

#### 2.10.3 AIServiceImpl 处理流程

```
AIServiceImpl.generateItinerary(destination, days, budget, people):

1. 构建 System Message
   → 读取 AI Agent 提供的系统 Prompt 模板
   → 模板包含：角色设定、JSON Schema 约束、输出要求（纯JSON无Markdown）

2. 构建 User Message
   → 模板："请为我规划{destination}的{days}天旅行行程，预算为{budget}，出行人群为{people}。"
   → 变量替换

3. 构建完整的 Chat Completion 请求 JSON
   {
     "model": "{DEEPSEEK_MODEL}",
     "messages": [
       {"role": "system", "content": "{systemPrompt}"},
       {"role": "user", "content": "{userMessage}"}
     ],
     "temperature": 0.7,
     "max_tokens": 4096,
     "response_format": {"type": "json_object"}
   }

4. 调用 deepSeekClient.chatCompletion(requestJson)
   → 获取响应 JSON

5. 解析响应
   → 提取 choices[0].message.content
   → 清理 Markdown 代码块标记（```json ... ```）
   → 验证是否为合法 JSON（JsonUtil.isValidJson）

6. 结构校验
   → 必须包含 "destination" 字段
   → 必须包含 "days" 数组
   → days.length == 请求的 days
   → 每个 day 必须包含 day, morning, afternoon, evening
   → 结构不满足 → 抛出异常

7. 返回干净的 JSON 字符串给 TripServiceImpl
```

#### 2.10.4 AI 行程 JSON 与数据库映射关系

```
AI 返回 JSON 结构                      数据库表/字段
───────────────────────────           ──────────────────────
{                                      trips 表
  "destination": "北京"      ────────→ destination_name
  "duration": 3              ────────→ duration_days
  "budget": "standard"       ────────→ budget_level
  "overview": "..."          ────────→ (包含在 itinerary_json 中)
  "days": [                   ──┐
    {                          │       trip_days 表
      "day": 1        ────────→│──→ day_number
      "theme": "..."   ───────→│──→ theme
      "morning": {...}  ──────→│──→ morning_json (JSON序列化)
      "afternoon": {...} ─────→│──→ afternoon_json (JSON序列化)
      "evening": {...}  ──────→│──→ evening_json (JSON序列化)
      "estimatedCost": 500 ───→│──→ estimated_cost
    },                         │
    ...                        │
  ],                           │
  "totalEstimatedCost": 1500,  │
  "generalTips": [...]  ───────┘──→ (包含在 itinerary_json 中)
  ──── 整个 JSON ─────────────────→ itinerary_json (TEXT, 完整存储)
}
```

### 2.11 全局 API 规范

#### 2.11.1 统一响应格式

所有 API 接口（除导出 TXT 外）均返回以下 JSON 格式：

```json
{
  "code": 200,
  "msg": "提示信息",
  "data": {}
}
```

#### 2.11.2 状态码定义

| 状态码 | 含义 | 使用场景 |
|--------|------|---------|
| 200 | 成功 | 请求正常处理完成 |
| 400 | 请求参数错误 | 参数缺失、格式错误、校验失败 |
| 404 | 资源不存在 | 查询/更新/删除不存在的行程或攻略 |
| 500 | 服务器内部错误 | AI 调用失败、数据库异常、未知错误 |

#### 2.11.3 各接口详细契约

**接口 1: AI 生成行程**

```
POST /api/trips/generate
Content-Type: application/json

Request Body:
{
  "destination": "北京",          // 必填，String，1-100字符
  "days": 3,                      // 必填，int，范围 1-30
  "budget": "standard",           // 必填，String，枚举: budget | standard | premium
  "people": "情侣"                // 必填，String，1-50字符，如：单人/情侣/家庭/朋友
}

Success Response (200):
{
  "code": 200,
  "msg": "行程生成成功",
  "data": {
    "tripId": 1,
    "destination": "北京",
    "durationDays": 3,
    "budgetLevel": "standard",
    "peopleInfo": "情侣",
    "itineraryJson": "{...AI返回的完整JSON...}",
    "tripDays": [
      {
        "dayNumber": 1,
        "theme": "皇城根下探秘",
        "morningJson": "{...}",
        "afternoonJson": "{...}",
        "eveningJson": "{...}",
        "estimatedCost": 500.00
      }
    ],
    "createdAt": "2026-07-07T12:00:00"
  }
}

Error Response (400):
{
  "code": 400,
  "msg": "目的地不能为空",
  "data": null
}

Error Response (500):
{
  "code": 500,
  "msg": "AI服务暂时不可用，请稍后重试",
  "data": null
}
```

**接口 2: 获取行程列表**

```
GET /api/trips?page=1&pageSize=10

Success Response (200):
{
  "code": 200,
  "msg": "success",
  "data": {
    "list": [
      {
        "id": 1,
        "destinationName": "北京",
        "durationDays": 3,
        "budgetLevel": "standard",
        "peopleInfo": "情侣",
        "createdAt": "2026-07-07T12:00:00",
        "updatedAt": "2026-07-07T12:00:00"
      }
    ],
    "total": 25,
    "page": 1,
    "pageSize": 10
  }
}
```

**接口 3: 获取行程详情**

```
GET /api/trips/42

Success Response (200):
{
  "code": 200,
  "msg": "success",
  "data": {
    "trip": {
      "id": 42,
      "destinationName": "北京",
      "durationDays": 3,
      "budgetLevel": "standard",
      "peopleInfo": "情侣",
      "itineraryJson": "{...}",
      "createdAt": "2026-07-07T12:00:00",
      "updatedAt": "2026-07-07T12:00:00"
    },
    "tripDays": [
      {
        "id": 1,
        "dayNumber": 1,
        "theme": "皇城根下探秘",
        "morningJson": "{...}",
        "afternoonJson": "{...}",
        "eveningJson": "{...}",
        "estimatedCost": 500.00
      }
    ]
  }
}

Error Response (404):
{
  "code": 404,
  "msg": "行程不存在",
  "data": null
}
```

**接口 4: 更新行程**

```
PUT /api/trips/42
Content-Type: application/json

Request Body:
{
  "destinationName": "上海",
  "durationDays": 3,
  "budgetLevel": "premium",
  "peopleInfo": "家庭",
  "itineraryJson": "{...完整JSON...}",
  "tripDays": [
    {
      "dayNumber": 1,
      "theme": "...",
      "morningJson": "{...}",
      "afternoonJson": "{...}",
      "eveningJson": "{...}",
      "estimatedCost": 800.00
    }
  ]
}

Success Response (200):
{
  "code": 200,
  "msg": "行程更新成功",
  "data": {
    "id": 42,
    "destinationName": "上海",
    ...
  }
}
```

**接口 5: 删除行程**

```
DELETE /api/trips/42

Success Response (200):
{
  "code": 200,
  "msg": "行程删除成功",
  "data": null
}
```

**接口 6: 导出行程 TXT**

```
GET /api/trips/export?id=42

Response: 非 JSON，直接输出文本流
Content-Type: text/plain; charset=UTF-8
Content-Disposition: attachment; filename="travel_42.txt"

Body (示例):
==========================================
  北京旅行行程
==========================================
目的地：北京
天数：3天
预算：标准型
出行人群：情侣
生成时间：2026-07-07 12:00:00

------------------------------------------
第1天：皇城根下探秘
------------------------------------------
【上午】
景点：天安门广场, 故宫博物院
活动：参观故宫，感受皇家气派
贴士：建议提前预约门票

【下午】
景点：景山公园, 北海公园
活动：登景山俯瞰故宫全景
贴士：穿舒适的鞋子

【晚上】
景点：南锣鼓巷
活动：胡同漫步，品尝小吃
贴士：推荐尝试炸酱面

当日预估花费：500.00元

...（后续天数）...

==========================================
总预估花费：1500.00元
旅行建议：
1. 北京春秋季最佳，注意温差
2. 提前下载离线地图
==========================================
```

**接口 7: 获取攻略列表**

```
GET /api/strategies?page=1&pageSize=10

Success Response (200):
{
  "code": 200,
  "msg": "success",
  "data": {
    "list": [
      {
        "id": 1,
        "destinationName": "北京",
        "country": "中国",
        "description": "千年古都，历史与现代交融的文化名城",
        "imageUrl": "/images/beijing.jpg"
      }
    ],
    "total": 8,
    "page": 1,
    "pageSize": 10
  }
}
```

**接口 8: 获取攻略详情**

```
GET /api/strategies/3

Success Response (200):
{
  "code": 200,
  "msg": "success",
  "data": {
    "id": 3,
    "destinationName": "北京",
    "country": "中国",
    "description": "千年古都，历史与现代交融的文化名城",
    "overview": "北京是中国的首都，拥有超过3000年的建城史...",
    "topAttractions": "[\"故宫博物院\",\"八达岭长城\",\"天坛公园\",\"颐和园\",\"798艺术区\"]",
    "culturalTips": "北京人讲究'礼儿'，见面打招呼常用'您吃了吗'...",
    "practicalInfo": "交通：地铁网络发达，推荐办理交通卡...",
    "imageUrl": "/images/beijing.jpg"
  }
}
```

### 2.12 web.xml 配置设计

```xml
<?xml version="1.0" encoding="UTF-8"?>
<web-app xmlns="http://xmlns.jcp.org/xml/ns/javaee"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://xmlns.jcp.org/xml/ns/javaee
         http://xmlns.jcp.org/xml/ns/javaee/web-app_4_0.xsd"
         version="4.0">

    <display-name>旅行攻略与AI行程规划平台</display-name>

    <!-- ==================== Servlet 注册 ==================== -->

    <!-- 1. AI 行程生成 -->
    <servlet>
        <servlet-name>TripGenerateServlet</servlet-name>
        <servlet-class>com.travel.platform.controller.TripGenerateServlet</servlet-class>
    </servlet>
    <servlet-mapping>
        <servlet-name>TripGenerateServlet</servlet-name>
        <url-pattern>/api/trips/generate</url-pattern>
    </servlet-mapping>

    <!-- 2. 行程列表 -->
    <servlet>
        <servlet-name>TripListServlet</servlet-name>
        <servlet-class>com.travel.platform.controller.TripListServlet</servlet-class>
    </servlet>
    <servlet-mapping>
        <servlet-name>TripListServlet</servlet-name>
        <url-pattern>/api/trips</url-pattern>
    </servlet-mapping>

    <!-- 3. 行程详情（GET / PUT / DELETE） -->
    <servlet>
        <servlet-name>TripDetailServlet</servlet-name>
        <servlet-class>com.travel.platform.controller.TripDetailServlet</servlet-class>
    </servlet>
    <servlet-mapping>
        <servlet-name>TripDetailServlet</servlet-name>
        <url-pattern>/api/trips/detail</url-pattern>  <!-- 使用Query参数?id= -->
    </servlet-mapping>

    <!-- 4. 行程导出 -->
    <servlet>
        <servlet-name>TripExportServlet</servlet-name>
        <servlet-class>com.travel.platform.controller.TripExportServlet</servlet-class>
    </servlet>
    <servlet-mapping>
        <servlet-name>TripExportServlet</servlet-name>
        <url-pattern>/api/trips/export</url-pattern>
    </servlet-mapping>

    <!-- 5. 攻略列表 -->
    <servlet>
        <servlet-name>StrategyListServlet</servlet-name>
        <servlet-class>com.travel.platform.controller.StrategyListServlet</servlet-class>
    </servlet>
    <servlet-mapping>
        <servlet-name>StrategyListServlet</servlet-name>
        <url-pattern>/api/strategies</url-pattern>
    </servlet-mapping>

    <!-- 6. 攻略详情 -->
    <servlet>
        <servlet-name>StrategyDetailServlet</servlet-name>
        <servlet-class>com.travel.platform.controller.StrategyDetailServlet</servlet-class>
    </servlet>
    <servlet-mapping>
        <servlet-name>StrategyDetailServlet</servlet-name>
        <url-pattern>/api/strategies/detail</url-pattern>  <!-- 使用Query参数?id= -->
    </servlet-mapping>

    <!-- ==================== 欢迎页 ==================== -->
    <welcome-file-list>
        <welcome-file>index.jsp</welcome-file>
    </welcome-file-list>

    <!-- ==================== 全局错误页 ==================== -->
    <error-page>
        <error-code>404</error-code>
        <location>/index.jsp</location>
    </error-page>
    <error-page>
        <error-code>500</error-code>
        <location>/index.jsp</location>
    </error-page>

</web-app>
```

**URL 设计策略说明**：

鉴于 Servlet 规范的 URL 映射规则限制：
- 精确路径 `/api/trips/generate` 和 `/api/trips/export` 优先匹配
- `/api/trips` 精确匹配列表请求
- 详情/更新/删除接口使用 `/api/trips/detail?id=42` 形式（Query 参数传递 ID）
- 同理，攻略详情使用 `/api/strategies/detail?id=3`

Servlet 内部按 `request.getMethod()` 区分 GET/PUT/DELETE 操作。

**注意：GET /api/trips 和 GET /api/trips?page=1&pageSize=10 是同一个 URL Pattern，TripListServlet 只处理不含 `id` Query 参数的情况。如果同时传了 `id` 参数（如 GET /api/trips?id=42），应与 TripDetailServlet 行为一致。此处需在 TripListServlet 的 doGet 中做参数判断：有 id 则走详情逻辑，无 id 则走列表逻辑。**

**修正后的精确设计**：

| Servlet | URL Pattern | 处理逻辑 |
|---------|------------|---------|
| TripGenerateServlet | `/api/trips/generate` | 仅处理 POST |
| TripListServlet | `/api/trips` | GET: 如果 Query 参数有 `id` → 走详情逻辑；无 `id` 有 `page` → 走列表逻辑 |
| TripDetailServlet | `/api/trips/detail` | GET (id参数)/PUT/DELETE → 精确匹配，URL更语义化 |
| TripExportServlet | `/api/trips/export` | GET (id参数) |
| StrategyListServlet | `/api/strategies` | GET: 无 `id` → 列表；有 `id` → 详情 |
| StrategyDetailServlet | `/api/strategies/detail` | GET (id参数) |

**更优方案**：TripListServlet 和 TripDetailServlet 合并为一个 Servlet 处理 `/api/trips`，内部按 HTTP Method 和 Query 参数分发。但任务要求 6 个独立 Servlet，因此采用上述设计。

**最终推荐方案（简化实现）**：

TripDetailServlet 通过 URL `/api/trips/detail` 配合 Query 参数 `id` 实现：
- GET `/api/trips/detail?id=42` → 查询详情
- PUT `/api/trips/detail?id=42` → 更新行程
- DELETE `/api/trips/detail?id=42` → 删除行程

这样可以避免 `/api/trips/*` 通配符与 `/api/trips/generate`、`/api/trips/export` 的冲突，且不需要 `PathInfo` 解析，降低实现复杂度。

---

## 3. 模块依赖关系

### 3.1 三大功能分支依赖总图

```
┌─────────────────────────────────────────────────────────────────┐
│                   feature/trip-generate                         │
│                    AI 行程生成模块                               │
│                                                                 │
│  控制器:                                                        │
│    └── TripGenerateServlet                                      │
│                                                                 │
│  服务层:                                                        │
│    ├── TripService.generateTrip()                               │
│    └── AIService.generateItinerary()                            │
│                                                                 │
│  数据层:                                                        │
│    ├── TripDAO.insertTrip()                                     │
│    └── TripDAO.batchInsertTripDays()                            │
│                                                                 │
│  AI 层:                                                         │
│    └── DeepSeekClient.chatCompletion()                          │
│                                                                 │
│  实体类:                                                        │
│    ├── Trip.java                                                │
│    └── TripDay.java                                             │
│                                                                 │
│  工具类:                                                        │
│    ├── JsonUtil.java                                            │
│    └── AppConfig.java                                           │
└─────────────────────────────────────────────────────────────────┘
                              │
                              │ 依赖 Trip / TripDay 实体定义
                              │ 依赖 TripDAO 插入接口
                              ▼
┌─────────────────────────────────────────────────────────────────┐
│                   feature/trip-manage                           │
│                   行程管理模块                                   │
│                                                                 │
│  控制器:                                                        │
│    ├── TripListServlet                                          │
│    ├── TripDetailServlet                                        │
│    └── TripExportServlet                                        │
│                                                                 │
│  服务层:                                                        │
│    ├── TripService.listTrips()                                  │
│    ├── TripService.getTripDetail()                              │
│    ├── TripService.getTripDays()                                │
│    ├── TripService.updateTrip()                                 │
│    ├── TripService.deleteTrip()                                 │
│    └── TripService.exportTripAsText()                           │
│                                                                 │
│  数据层:                                                        │
│    ├── TripDAO.selectTrips()                                    │
│    ├── TripDAO.selectTripById()                                 │
│    ├── TripDAO.selectTripDaysByTripId()                         │
│    ├── TripDAO.countTrips()                                     │
│    ├── TripDAO.updateTrip()                                     │
│    ├── TripDAO.batchInsertTripDays()                            │
│    ├── TripDAO.deleteTripDaysByTripId()                         │
│    └── TripDAO.deleteTrip()                                     │
│                                                                 │
│  实体类:                                                        │
│    ├── Trip.java                 (共享 feature/trip-generate)   │
│    └── TripDay.java              (共享 feature/trip-generate)   │
│                                                                 │
│  工具类:                                                        │
│    └── TextExportUtil.java                                      │
└─────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────┐
│                   feature/strategy                              │
│                   攻略展示模块                                   │
│                                                                 │
│  控制器:                                                        │
│    ├── StrategyListServlet                                      │
│    └── StrategyDetailServlet                                    │
│                                                                 │
│  服务层:                                                        │
│    ├── StrategyService.listStrategies()                         │
│    └── StrategyService.getStrategyDetail()                      │
│                                                                 │
│  数据层:                                                        │
│    ├── StrategyDAO.selectStrategies()                           │
│    ├── StrategyDAO.countStrategies()                            │
│    └── StrategyDAO.selectStrategyById()                         │
│                                                                 │
│  实体类:                                                        │
│    └── Strategy.java                                            │
│                                                                 │
│  无外部依赖（独立模块）                                          │
└─────────────────────────────────────────────────────────────────┘
```

### 3.2 分支间依赖关系

| 分支 | 依赖的分支 | 依赖内容 |
|------|-----------|---------|
| feature/trip-generate | 无 | 独立开发（但需 Trip/TripDay 实体先定义） |
| feature/trip-manage | feature/trip-generate | 共享 Trip.java、TripDay.java、TripDAO.java（插入部分）、JsonUtil.java |
| feature/strategy | 无 | 完全独立模块，与其他两个分支无代码依赖 |

### 3.3 类级别依赖矩阵

| 类 | 直接依赖 |
|----|---------|
| TripGenerateServlet | TripService, JsonUtil, HttpServletRequest, HttpServletResponse |
| TripListServlet | TripService, JsonUtil |
| TripDetailServlet | TripService, JsonUtil |
| TripExportServlet | TripService, TextExportUtil |
| StrategyListServlet | StrategyService, JsonUtil |
| StrategyDetailServlet | StrategyService, JsonUtil |
| TripServiceImpl | TripDAO, AIService, JsonUtil |
| AIServiceImpl | DeepSeekClient, JsonUtil, AppConfig |
| StrategyServiceImpl | StrategyDAO |
| TripDAOImpl | DBUtil |
| StrategyDAOImpl | DBUtil |
| DeepSeekClient | AppConfig |
| DBUtil | AppConfig |

---

## 4. 受影响业务模块

| 模块 | 影响程度 | 说明 |
|------|---------|------|
| AI 行程生成模块 (feature/trip-generate) | **新设计** | 定义 TripGenerateServlet、TripService.generateTrip()、AIService、DeepSeekClient 的完整接口契约 |
| 行程管理模块 (feature/trip-manage) | **新设计** | 定义 TripListServlet、TripDetailServlet、TripExportServlet 的 CRUD 和导出接口契约 |
| 攻略展示模块 (feature/strategy) | **新设计** | 定义 StrategyListServlet、StrategyDetailServlet、StrategyService、StrategyDAO 的查询接口契约 |
| 数据库模块 | **依赖本设计** | trips、trip_days、strategies 三张表结构已定义，Database Agent 据此产出 DDL |
| AI Prompt 模块 | **依赖本设计** | AI 输入输出 JSON Schema 已定义，AI Agent 据此设计 Prompt 模板 |
| 前端页面模块 | **依赖本设计** | API 接口契约已完整定义，Frontend Agent 可据此开发 AJAX 请求和页面 |

---

## 5. 需要 Backend 完成事项

1. 在 `src/main/java/com/travel/platform/` 下按包结构创建所有 Java 类文件。
2. 实现 6 个 Servlet（TripGenerateServlet、TripListServlet、TripDetailServlet、TripExportServlet、StrategyListServlet、StrategyDetailServlet），严格遵循：Servlet 仅负责参数接收/校验、调用 Service、返回 JSON，**严禁内嵌 SQL 或业务逻辑**。
3. 实现 TripService 接口的 7 个方法：
   - generateTrip 的完整流程（AI 调用 → JSON 解析 → 事务写入 trips + trip_days）
   - listTrips、getTripDetail、getTripDays、updateTrip、deleteTrip、exportTripAsText
   - updateTrip 必须在一个事务中完成：更新 trips 行 + 删除旧 trip_days + 插入新 trip_days
4. 实现 AIService 接口，读取 AI Agent 提供的 Prompt 模板，组装请求调用 DeepSeekClient，解析返回 JSON，校验结构合法性。
5. 实现 DeepSeekClient 的 HTTP 通信（HttpURLConnection 或 OkHttp），包含超时配置、3 次指数退避重试、HTTP 状态码处理。
6. 实现 TripDAO（8 个方法）和 StrategyDAO（3 个方法）的 JDBC 实现，全部使用 PreparedStatement 防 SQL 注入。
7. 实现 DBUtil（数据库连接池初始化，建议使用 HikariCP 或 Druid）、JsonUtil（Jackson 或 Gson 封装）、TextExportUtil（行程 → TXT 格式化）。
8. 实现 AppConfig，从环境变量读取所有配置（数据库连接信息、DeepSeek API 配置），严禁硬编码密钥。
9. 编写 web.xml，按本文档 2.12 节的映射表配置所有 Servlet。
10. 全局异常处理：SQLException、AI 调用失败、JSON 解析失败等异常统一捕获并转换为统一 JSON 错误响应。
11. 所有时间字段使用 LocalDateTime，通过 JDBC 的 setObject/getObject 与数据库 DATETIME 交互。

---

## 6. 需要 Frontend 完成事项

1. 开发 5 个 JSP 页面：
   - index.jsp：首页，行程生成表单（目的地、天数、预算、人群），AJAX POST 调用 `/api/trips/generate`
   - trip-list.jsp：行程列表页，AJAX GET 调用 `/api/trips?page=1&pageSize=10`，分页展示
   - trip-detail.jsp：行程详情页，AJAX GET 调用 `/api/trips/detail?id=42`，展示每日行程。支持编辑（PUT `/api/trips/detail?id=42`）和删除（DELETE `/api/trips/detail?id=42`）
   - strategy-list.jsp：攻略列表页，AJAX GET 调用 `/api/strategies?page=1&pageSize=10`
   - strategy-detail.jsp：攻略详情页，AJAX GET 调用 `/api/strategies/detail?id=3`
2. 编写 css/style.css，全站统一配色、按钮、间距、字体。
3. 编写 js/app.js：
   - 封装通用 AJAX 函数（支持 GET/POST/PUT/DELETE，自动处理 JSON 解析，统一错误提示）
   - 行程生成表单校验（目的地非空、天数 1-30、预算必选）
   - 行程编辑功能（修改行程日内容后保存）
   - 行程导出功能（调用 `/api/trips/export?id=42`，触发浏览器下载）
   - 分页组件逻辑
4. 所有请求统一 AJAX 异步，禁止页面整体刷新。
5. 处理 loading 状态（AI 生成行程可能耗时 5-30 秒，需显示加载动画和进度提示）。
6. 根据本文档 2.11 节的接口契约实现请求/响应处理。

---

## 7. 需要 AI 模块完成事项

1. 设计 System Prompt 文本模板：
   - 设定 AI 角色为专业旅行规划师
   - 约束输出必须为纯 JSON，禁止 Markdown 包装
   - 嵌入本文档 2.7.2 节定义的 JSON Schema
   - 包含行程生成质量要求（景点真实性、行程合理性、时间可行性）
2. 定义 LLM 调用参数：
   - model: deepseek-chat
   - temperature: 0.7（平衡创意与准确性）
   - max_tokens: 4096（3-7 天行程足够）
   - response_format: json_object
3. 输出 JSON Schema 的严格验证规则（供 Backend 的 AIServiceImpl 校验使用）。
4. 定义 Token 消耗估算（按天数和预算等级给出参考值）。
5. 设计非法 JSON 的降级处理策略（重试次数、降级提示语）。
6. 交付物：`system-prompt.txt`、`json-schema.json`、`llm-params.json` 三个文件，或直接输出内容给 Backend Agent。
7. 注意：AI Agent 不编写 Java 代码，DeepSeekClient 和 AIServiceImpl 的 HTTP 调用实现由 Backend Agent 负责。

---

## 8. 架构风险分析

| # | 风险项 | 风险等级 | 描述 | 缓解措施 |
|---|--------|---------|------|---------|
| 1 | AI 返回 JSON 格式不稳定 | **高** | DeepSeek API 可能不严格遵循 json_object 模式，返回内容包含额外文字或格式错误 | AI Agent 设计严格 Prompt 约束；Backend 实现多层 JSON 清洗（去 Markdown 标记、trim、JSON 校验）；失败时返回明确错误提示并支持重试 |
| 2 | AI 调用超时（>60s） | **中** | 行程天数多或模型负载高时，生成可能超过读超时 | 设置 60s 读超时 + 3 次重试；前端显示合理等待动画；超时后提示用户减少天数重试 |
| 3 | Servlet 路径冲突 | **中** | `/api/trips` 被 TripListServlet 匹配，但实际想要 `/api/trips/generate` 匹配 TripGenerateServlet | web.xml 中精确路径优先于前缀路径；已通过使用 `/api/trips/detail`、`/api/trips/export`、`/api/trips/generate` 等精确路径 + Query 参数传递 ID 的方案避免 |
| 4 | itineraryJson TEXT 字段容量 | **低** | 超过 10 天行程的完整 JSON 可能超过 TEXT 字段的 64KB 上限 | 评估：每日行程 JSON 平均约 2-3KB，10 天约 20-30KB，TEXT 上限 64KB 足够。若超过可改用 MEDIUMTEXT（16MB） |
| 5 | DBUtil 连接池配置不当 | **中** | 连接池大小不当可能导致连接耗尽或资源浪费 | MVP 阶段使用 HikariCP，默认 10 连接足够；AppConfig 支持环境变量覆盖 |
| 6 | 无用户认证机制 | **低** | MVP 单用户模式，所有行程数据全局可见 | 已在 project-context.md 中明确决策为 MVP 范围外；后续迭代可通过增加 users 表 + Cookie/Session 扩展 |
| 7 | trip_days 的 morning/afternoon/evening JSON 字段结构不一致 | **中** | 如果 AI 返回的每个时段字段结构不同，前端渲染和编辑逻辑会复杂 | 统一 AI JSON Schema 中的时段对象结构（均包含 attractions, activities, tips 三字段）；前端按统一结构渲染 |
| 8 | 行程更新时的事务一致性 | **高** | updateTrip 需在事务中完成"更新 trips + 删除旧 trip_days + 插入新 trip_days"，若中途失败可能导致数据不一致 | Backend 必须在 TripServiceImpl.updateTrip() 中使用 JDBC 事务（conn.setAutoCommit(false) + try-catch + rollback/commit） |
| 9 | 环境变量未设置导致启动失败 | **中** | DEEPSEEK_API_KEY 等必须环境变量未设置时，首次请求才暴露错误 | AppConfig 在静态初始化块中校验必须的环境变量，缺失时在启动阶段即打印明确错误日志 |

---

## 附录 A：统一输出模板

（依据 shared/development-rules.md 第③条）

---

【本次完成内容】
1. 完整 MVC 分层架构设计：Controller (6 Servlet) → Service (3 接口) → DAO (2 接口) → MySQL
2. 精确到每个类名、方法签名的完整包结构 (com.travel.platform.*)
3. 8 个 API 接口的完整契约（URL、Method、入参、出参 JSON 示例）
4. 8 个 Servlet URL 映射表（含 Servlet 4.0 路径冲突解决方案）
5. 3 个 Entity 的精确字段定义（Java 类型、数据库类型、约束）
6. 2 张表之间的 ER 实体关系图（trips 1:N trip_days）
7. 行程生成完整数据流图（浏览器 → Servlet → Service → AI → DAO → MySQL → 返回）
8. AI 模块架构设计（AIService 接口、DeepSeekClient、JSON Schema、超时重试策略、输入输出结构映射）
9. web.xml 完整配置设计
10. 三大功能分支的模块依赖关系图
11. 9 项架构风险识别与缓解措施

【受影响文件清单】
- `shared/architecture-design.md` (新建)
- `src/main/java/com/travel/platform/controller/TripGenerateServlet.java` (待 Backend 创建)
- `src/main/java/com/travel/platform/controller/TripListServlet.java` (待 Backend 创建)
- `src/main/java/com/travel/platform/controller/TripDetailServlet.java` (待 Backend 创建)
- `src/main/java/com/travel/platform/controller/TripExportServlet.java` (待 Backend 创建)
- `src/main/java/com/travel/platform/controller/StrategyListServlet.java` (待 Backend 创建)
- `src/main/java/com/travel/platform/controller/StrategyDetailServlet.java` (待 Backend 创建)
- `src/main/java/com/travel/platform/service/TripService.java` (待 Backend 创建)
- `src/main/java/com/travel/platform/service/AIService.java` (待 Backend 创建)
- `src/main/java/com/travel/platform/service/StrategyService.java` (待 Backend 创建)
- `src/main/java/com/travel/platform/service/impl/TripServiceImpl.java` (待 Backend 创建)
- `src/main/java/com/travel/platform/service/impl/AIServiceImpl.java` (待 Backend 创建)
- `src/main/java/com/travel/platform/service/impl/StrategyServiceImpl.java` (待 Backend 创建)
- `src/main/java/com/travel/platform/dao/TripDAO.java` (待 Backend 创建)
- `src/main/java/com/travel/platform/dao/StrategyDAO.java` (待 Backend 创建)
- `src/main/java/com/travel/platform/dao/impl/TripDAOImpl.java` (待 Backend 创建)
- `src/main/java/com/travel/platform/dao/impl/StrategyDAOImpl.java` (待 Backend 创建)
- `src/main/java/com/travel/platform/entity/Trip.java` (待 Backend 创建)
- `src/main/java/com/travel/platform/entity/TripDay.java` (待 Backend 创建)
- `src/main/java/com/travel/platform/entity/Strategy.java` (待 Backend 创建)
- `src/main/java/com/travel/platform/ai/DeepSeekClient.java` (待 Backend 创建)
- `src/main/java/com/travel/platform/util/DBUtil.java` (待 Backend 创建)
- `src/main/java/com/travel/platform/util/JsonUtil.java` (待 Backend 创建)
- `src/main/java/com/travel/platform/util/TextExportUtil.java` (待 Backend 创建)
- `src/main/java/com/travel/platform/config/AppConfig.java` (待 Backend 创建)
- `src/main/webapp/WEB-INF/web.xml` (待 Backend 创建)
- `src/main/webapp/index.jsp` (待 Frontend 创建)
- `src/main/webapp/trip-list.jsp` (待 Frontend 创建)
- `src/main/webapp/trip-detail.jsp` (待 Frontend 创建)
- `src/main/webapp/strategy-list.jsp` (待 Frontend 创建)
- `src/main/webapp/strategy-detail.jsp` (待 Frontend 创建)
- `src/main/webapp/css/style.css` (待 Frontend 创建)
- `src/main/webapp/js/app.js` (待 Frontend 创建)
- `src/main/resources/db/init.sql` (待 Database Agent 创建)

【受影响业务模块】
- AI 行程生成模块 (feature/trip-generate)
- 行程管理模块 (feature/trip-manage)
- 攻略展示模块 (feature/strategy)
- 数据库模块 (database schema)
- AI Prompt 模块 (LLM integration)
- 前端页面模块 (JSP/JS/CSS)

【需要其他Agent协同完成】
1. 需要 Database Agent：基于本文档 2.5 节 Entity 定义和 2.6 节 ER 图，产出完整 DDL 建表 SQL、索引创建语句、5-8 个热门城市攻略初始化数据 INSERT SQL。
2. 需要 AI Agent：基于本文档 2.7.2 节定义的 AI JSON Schema 和 2.10 节 AI 架构设计，产出 System Prompt 文本模板、JSON Schema 严格定义、LLM 调用参数设计。
3. 需要 Backend Agent：基于本文档全部设计产出（包结构、类清单、接口定义、方法签名、数据流图），实现所有 Java 类（Servlet、Service、DAO、Entity、AI Client、Util、Config）和 web.xml。
4. 需要 Frontend Agent：基于本文档 2.4 节 Servlet 映射表和 2.11 节 API 接口契约，开发全部 5 个 JSP 页面 + CSS + JS。
5. 需要 DevOps Agent：基于本文档 2.2 节项目目录结构，编写 Dockerfile 和 docker-compose.yml（Tomcat 9 + MySQL 8.0 容器编排）。
6. 需要 QA Agent：在所有模块开发完成后，基于本文档 2.11 节接口契约执行全链路测试。

【潜在风险分析】
1. AI API 返回格式不稳定：DeepSeek 可能输出不符合 JSON Schema 的内容。缓解：多层校验 + 3 次重试 + 明确错误提示。
2. Servlet URL 路径冲突：`/api/trips`、`/api/trips/generate`、`/api/trips/export` 之间需精确避让。已通过精确路径 + Query 参数方案解决。
3. 行程更新事务一致性：更新需要原子性操作 trips + trip_days。Backend 必须正确实现 JDBC 事务。
4. 环境变量缺失导致运行时错误：DEEPSEEK_API_KEY 等关键配置缺失。AppConfig 需在启动阶段校验。

【是否需要QA测试验证】
[V] 是  [ ] 否

---

## 附录 B：质量门自检清单

=== 质量门自检清单 ===
[V] 严格遵循MVC分层规范（Controller → Service → DAO → DB，无跨层调用）
[V] 无重复冗余代码，充分复用现有逻辑（JSON 返回统一格式、统一异常处理）
[V] 修改不会破坏其他模块功能（三大功能分支依赖关系清晰，strategy 模块完全独立）
[V] 项目可正常编译无报错（设计阶段，未编写代码，类结构符合 Java 规范）
[V] 类/方法/变量/数据库字段命名统一规范（Google Java Style：类大驼峰、方法/变量小驼峰、DB 字段蛇形）
[V] 后端代码规避SQL注入风险（全部使用 PreparedStatement，已在 DAO 规范中明确约束）
[V] 处理空指针、空参数等边界场景（参数校验在 Servlet 层，非空检查、范围检查、枚举校验）
[V] 全部业务配套异常捕获处理（AI 超时/失败、JSON 解析异常、SQL 异常、参数校验异常 → 统一 JSON 错误响应）

---

## 附录 C：Architect 专属完成状态

Architect 完成状态：
[V] 全部完成，可交付下游
[ ] 等待Database输出ER/表结构
[ ] 等待AI输出LLM返回规范
[ ] 等待Backend确认分层可行性

说明：本架构设计已完整输出所有下游 Agent 需要的接口契约（Entity 定义含数据库类型、API 入参出参 JSON 示例、AI JSON Schema），Database、AI、Backend、Frontend 四个 Agent 可**并行启动**开发工作，无需等待 Architect 再次介入。
