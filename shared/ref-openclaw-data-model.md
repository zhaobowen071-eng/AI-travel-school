# 参考：OpenClaw Tour Planner 数据模型 → DB Schema 设计

> 来源：openclaw.tours-main/src/types.ts
> 用途：Database Agent 设计 MySQL 表结构时参考
> 注意：此为设计参考，最终表结构需遵循 database-standard.md 规范

## 一、核心实体关系

```
PlanRequest (入参)
    │
    ▼
Destination (目的地) ──→ WeatherForecast (天气)
    │
    ▼
Itinerary (行程)
    ├── DayPlan[] (每日计划)
    │     ├── Activity[] (活动)
    │     ├── TransportOption[] (交通)
    │     └── meals (餐饮)
    ├── BudgetBreakdown (预算明细)
    ├── packingList[] (行李清单)
    ├── culturalTips[] (文化提示)
    └── emergencyInfo (紧急信息)
```

## 二、字段映射：TypeScript 类型 → MySQL 列

### Destination（目的地表）
| TS 字段 | MySQL 列 | 类型 | 说明 |
|---------|----------|------|------|
| name | destination_name | VARCHAR(100) | 城市名 |
| country | country | VARCHAR(50) | 国家 |
| coordinates.lat | latitude | DECIMAL(9,6) | 纬度 |
| coordinates.lon | longitude | DECIMAL(9,6) | 经度 |
| timezone | timezone | VARCHAR(50) | 时区 |
| currency | currency | CHAR(3) | 货币代码 |
| language | language | VARCHAR(50) | 主要语言 |

### PlanRequest（行程生成请求 → 对应 AI 入参 JSON）
| TS 字段 | 说明 | 示例值 |
|---------|------|--------|
| destination | 目的地名称 | "Tokyo" |
| durationDays | 天数 | 5 |
| startDate | 出发日期(可选) | "2026-04-15" |
| budgetLevel | 预算档位 | "budget" / "mid-range" / "luxury" |
| interests | 兴趣标签(可选) | ["food", "history"] |
| travelStyle | 节奏 | "relaxed" / "moderate" / "packed" |
| travelers.adults | 成人数量 | 2 |
| travelers.children | 儿童数量(可选) | 1 |

### Itinerary（行程主表）
| TS 字段 | MySQL 列 | 类型 | 说明 |
|---------|----------|------|------|
| - | id | INT AUTO_INCREMENT PK | 主键 |
| destination.name | destination_name | VARCHAR(100) | 目的地 |
| durationDays | duration_days | INT | 总天数 |
| startDate | start_date | DATE | 开始日期 |
| endDate | end_date | DATE | 结束日期 |
| generatedAt | created_at | DATETIME | 生成时间 |
| - | updated_at | DATETIME | 最后修改时间 |

### DayPlan（每日计划表）
| TS 字段 | MySQL 列 | 类型 | 说明 |
|---------|----------|------|------|
| - | id | INT AUTO_INCREMENT PK | 主键 |
| - | itinerary_id | INT FK | 关联行程 |
| day | day_number | INT | 第几天(1-based) |
| date | plan_date | DATE | 日期 |
| theme | theme | VARCHAR(100) | 当日主题 |
| estimatedCost | estimated_cost | DECIMAL(10,2) | 当日预估花费 |

### Activity（活动表）
| TS 字段 | MySQL 列 | 类型 | 说明 |
|---------|----------|------|------|
| - | id | INT AUTO_INCREMENT PK | 主键 |
| - | day_plan_id | INT FK | 关联日计划 |
| time | start_time | TIME | 开始时间 |
| name | activity_name | VARCHAR(200) | 活动名称 |
| description | description | TEXT | 描述 |
| type | activity_type | ENUM | attraction/transit/meal/free-time/accommodation |
| duration | duration_hours | DECIMAL(3,1) | 时长(小时) |
| cost | cost | DECIMAL(8,2) | 费用 |
| - | time_block | ENUM('morning','afternoon','evening') | 时段 |
| bookingRequired | booking_required | BOOLEAN | 是否需要预订 |

### BudgetBreakdown（预算明细 → 可存为行程表字段或独立表）
| TS 字段 | MySQL 列 | 类型 | 说明 |
|---------|----------|------|------|
| accommodation.min/max | budget_accommodation_min/max | DECIMAL(10,2) | 住宿 |
| food.min/max | budget_food_min/max | DECIMAL(10,2) | 餐饮 |
| activities.min/max | budget_activities_min/max | DECIMAL(10,2) | 活动 |
| transport.min/max | budget_transport_min/max | DECIMAL(10,2) | 交通 |
| miscellaneous.min/max | budget_misc_min/max | DECIMAL(10,2) | 杂项 |
| total.min/max | budget_total_min/max | DECIMAL(10,2) | 总计 |
| currency | currency | CHAR(3) | 货币 |

## 三、建议的数据库 ER 关系

```
users (用户表，后续扩展)
  │ 1:N
  ▼
itineraries (行程主表)
  │ 1:N
  ├── day_plans (每日计划)
  │     │ 1:N
  │     └── activities (活动)
  │
  └── destinations (目的地，可独立复用)
```

## 四、关键设计要点

1. **行程与日计划是 1:N**，日计划与活动是 1:N
2. **预算可作为行程表的内嵌字段**，不需独立表（除非需要多币种历史）
3. **packingList / culturalTips / emergencyInfo** 可存为 JSON 字段或独立 TEXT 列
4. **interests 标签**建议用逗号分隔的 VARCHAR 或 JSON 数组
5. 活动按 time_block（早/中/晚）分组显示，这是前端展示的核心逻辑
