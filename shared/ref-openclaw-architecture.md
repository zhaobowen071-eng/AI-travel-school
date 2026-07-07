# 参考：OpenClaw Tour Planner 系统架构

> 来源：openclaw.tours-main/SKILL.md + ANALYSIS.md + src/index.ts
> 用途：Architect 设计 MVC 分层和模块依赖时参考
> 注意：参考架构思想，具体分层遵循项目 MVC 规范

## 一、数据流架构

```
┌────────────────────────────────────────────────────┐
│                    用户请求                         │
│   destination + days + budget + interests + style  │
└──────────────────────┬─────────────────────────────┘
                       │
                       ▼
┌─────────────────────────────────────────┐
│          Controller (Servlet)           │
│  接收参数 → 校验 → 调用 Service         │
└──────────────────────┬──────────────────┘
                       │
                       ▼
┌─────────────────────────────────────────┐
│            Service Layer                │
│                                         │
│  ┌──────────┐  ┌──────────┐  ┌───────┐ │
│  │GeoService│  │WeatherSvc│  │GuideSvc│ │
│  │(Nominatim)│ │(OpenMeteo)│ │(Wikivoy)│ │
│  └────┬─────┘  └────┬─────┘  └───┬───┘ │
│       │              │            │      │
│       └──────────────┼────────────┘      │
│                      │                   │
│                      ▼                   │
│              ┌──────────────┐            │
│              │  AIService   │            │
│              │ (OpenAI API) │            │
│              └──────┬───────┘            │
│                     │                    │
│                     ▼                    │
│              ┌──────────────┐            │
│              │ BudgetEngine │            │
│              └──────┬───────┘            │
└─────────────────────┼────────────────────┘
                      │
                      ▼
┌─────────────────────────────────────────┐
│              DAO Layer                  │
│   TripDAO → Itinerary + DayPlan +       │
│   Activity CRUD (MySQL via JDBC)        │
└──────────────────────┬──────────────────┘
                       │
                       ▼
┌─────────────────────────────────────────┐
│              MySQL Database             │
│   itineraries / day_plans / activities  │
│   destinations / strategies             │
└─────────────────────────────────────────┘
```

## 二、模块依赖关系

```
Controller (Servlet)
  │
  ├── TripGenerateServlet ──→ TripService ──→ GeoService
  │                              │             WeatherService
  │                              │             GuideService
  │                              │             AIService
  │                              │             BudgetService
  │                              │
  ├── TripManageServlet ────→ TripService ──→ TripDAO
  │                                           DayPlanDAO
  │                                           ActivityDAO
  │
  └── StrategyServlet ──────→ GuideService ─→ WikivoyageClient
```

## 三、项目包结构建议

```
com.travel.platform
├── controller/          # Servlet 控制器
│   ├── TripGenerateServlet.java
│   ├── TripManageServlet.java
│   └── StrategyServlet.java
├── service/             # 业务逻辑层
│   ├── TripService.java
│   ├── GeoService.java
│   ├── WeatherService.java
│   ├── GuideService.java
│   ├── AIService.java
│   └── BudgetService.java
├── dao/                 # 数据访问层
│   ├── TripDAO.java
│   ├── DayPlanDAO.java
│   └── ActivityDAO.java
├── entity/              # 实体类
│   ├── Itinerary.java
│   ├── DayPlan.java
│   ├── Activity.java
│   ├── Destination.java
│   └── PlanRequest.java
├── util/                # 工具类
│   ├── HttpClientUtil.java
│   ├── JsonParserUtil.java
│   ├── CacheUtil.java
│   └── RateLimiter.java
└── config/              # 配置
    └── AppConfig.java
```

## 四、API 调用超时与重试策略

| 外部服务 | 连接超时 | 读取超时 | 重试次数 | 重试间隔 |
|----------|----------|----------|----------|----------|
| Nominatim | 5s | 10s | 2 | 2s |
| Open-Meteo | 5s | 8s | 1 | 无（直接降级） |
| Wikivoyage | 5s | 10s | 1 | 无（使用空模板） |
| OpenAI API | 10s | 30s | 3 | 2s 指数退避 |

## 五、三大功能分支的模块划分

### feature/trip-generate（AI 行程生成）
- TripGenerateServlet
- TripService.generateTrip()
- GeoService, WeatherService, GuideService（数据收集）
- AIService（核心：Prompt 构建 + LLM 调用 + JSON 解析）
- BudgetService（预算计算）
- 依赖：Destination Entity, PlanRequest Entity, Itinerary Entity

### feature/trip-manage（行程管理）
- TripManageServlet（CRUD + 导出）
- TripService (save/update/delete/list/export)
- TripDAO, DayPlanDAO, ActivityDAO
- 导出功能：生成文本格式 → response.getOutputStream()
- 依赖：feature/trip-generate 的 Entity 定义

### feature/strategy（攻略展示）
- StrategyServlet
- GuideService（调用 Wikivoyage API）
- 静态数据兜底（热门城市预置攻略 JSON）
- 攻略列表页 + 详情页
