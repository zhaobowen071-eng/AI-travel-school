# 项目上下文（Project Context）
## 说明
本文件是整个 Multi-Agent 系统的唯一项目状态来源。
Project Manager 每次启动必须首先读取本文件，完成任务后必须更新本文件。
所有 Agent 可通过本文件了解项目当前状态，无需依赖对话上下文。

## 项目简介
旅行攻略与 AI 行程规划平台 — 轻量化旅行规划工具，用户输入目的地、出行天数、预算，调用 LLM 生成结构化每日行程方案。

## 项目目录结构
```

项目根目录/
├─ src/
│  └─ main/
│     ├─ java/
│     │  └─ com/travel/
│     │     ├─ controller/     # Servlet 控制器
│     │     ├─ service/        # 业务逻辑层
│     │     ├─ dao/            # 数据访问层
│     │     ├─ entity/         # 实体类
│     │     ├─ util/           # 通用工具类
│     │     ├─ ai/             # AI API 调用封装（OpenAIClient、AIService）
│     │     └─ config/         # 配置常量
│     ├─ webapp/
│     │  ├─ WEB-INF/
│     │  │  └─ web.xml
│     │  ├─ index.jsp          # 首页/行程生成页
│     │  ├─ trip-detail.jsp    # 行程详情页
│     │  ├─ trip-list.jsp      # 行程列表页
│     │  ├─ strategy-list.jsp  # 攻略列表页
│     │  ├─ strategy-detail.jsp # 攻略详情页
│     │  ├─ css/
│     │  │  └─ style.css       # 全局样式
│     │  └─ js/
│     │     └─ app.js          # 全局交互脚本
│     └─ resources/
│        └─ db/
│           └─ init.sql        # 数据库初始化脚本
├─ docker/
│  ├─ Dockerfile
│  └─ docker-compose.yml
└─ shared/                      # Agent 规范文档
```

## 页面清单
| 页面 | 文件名 | 状态 |
|------|--------|------|
| 首页/行程生成页 | index.jsp | 待开发 |
| 行程详情页 | trip-detail.jsp | 待开发 |
| 行程列表页 | trip-list.jsp | 待开发 |
| 攻略列表页 | strategy-list.jsp | 待开发 |
| 攻略详情页 | strategy-detail.jsp | 待开发 |

## 数据库表（MVP）
| 表名 | 说明 | 状态 |
|------|------|------|
| trips | 行程主表（目的地、天数、预算、状态） | 待设计 |
| trip_days | 行程日明细表（每天上午/下午/晚上活动JSON） | 待设计 |
| strategies | 攻略表（热门城市预置数据） | 待设计 |

注：MVP 不包含 users 表，单用户模式。

## API 列表（MVP）
| 方法 | 路径 | 说明 | 状态 |
|------|------|------|------|
| POST | /api/trips/generate | AI生成行程 | 待开发 |
| GET | /api/trips | 获取行程列表 | 待开发 |
| GET | /api/trips/{id} | 获取行程详情 | 待开发 |
| PUT | /api/trips/{id} | 编辑行程（更新整个行程JSON） | 待开发 |
| DELETE | /api/trips/{id} | 删除行程 | 待开发 |
| GET | /api/trips/{id}/export | 导出行程txt | 待开发 |
| GET | /api/strategies | 获取攻略列表 | 待开发 |
| GET | /api/strategies/{id} | 获取攻略详情 | 待开发 |

## MVPH关键设计决策
1. 移除外部API集成（Nominatim、Open-Meteo、Wikivoyage），由DeepSeek AI直接生成完整行程
2. 策略模块使用预置静态数据，5-8个热门城市，无需外部API
3. 预算计算：简单Java公式，不做国家系数调整
4. 单用户模式，无认证/登录系统
5. 行程JSON体量可控（通常<50KB），存储为JSON TEXT字段

## 开发进度
- [x] Phase 0: PM 需求分析与任务拆分 (2026-07-07)
- [ ] Phase 1: Architect 架构设计（进行中）
- [ ] Phase 2: Database 数据库设计
- [ ] Phase 3: AI Prompt 与 JSON Schema 设计
- [ ] Phase 4: Backend Servlet/Service/DAO 开发
- [ ] Phase 5: Frontend JSP 页面开发
- [ ] Phase 6: QA 全链路测试
- [ ] Phase 7: DevOps Docker 部署

## 当前待办（TODO）
1. Architect Agent: 完成 MVC 架构设计，输出包结构、Servlet 映射表、Entity 定义、数据流图
2. 创建 Git 仓库并建立三个功能分支 (feature/trip-generate, feature/trip-manage, feature/strategy)

## 已完成事项（DONE）
1. PM 完成全部需求文档和参考项目阅读分析
2. PM 完成 MVP 功能范围确认
3. PM 决策：移除外部 API 集成（Nominatim/Weather/Wikivoyage），由 AI Prompt 直接生成完整行程
4. PM 决策：策略模块使用预置静态数据，无需外部 API
5. PM 完成 7 阶段开发计划制定
6. PM 输出 Architect Agent 任务规格书

## 当前阻塞（BLOCKED）
（无阻塞项）
