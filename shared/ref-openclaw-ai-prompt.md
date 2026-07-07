# 参考：OpenClaw Tour Planner AI Prompt 设计

> 来源：openclaw.tours-main/src/planners/itinerary.ts + SKILL.md
> 用途：AI Agent 设计 LLM 调用 Prompt 和 JSON Schema 时参考
> 注意：项目使用 OpenAI Compatible API，最终 Prompt 由 AI Agent 设计

## 一、行程生成的完整 Pipeline

```
用户输入(destination, days, budget, interests)
    │
    ▼
[1] 地理编码 ──→ 解析城市名→坐标+国家+货币
    │
    ▼
[2] 并行获取 ──→ 天气数据 + Wikivoyage攻略
    │
    ▼
[3] AI 引擎 ────→ 根据上述数据生成每日行程
    │
    ▼
[4] 格式化 ────→ Markdown / JSON 输出
```

## 二、LLM 入参 JSON Schema（核心参考）

```json
{
  "destination": "Tokyo",
  "duration_days": 5,
  "start_date": "2026-04-15",
  "budget_level": "mid-range",
  "travelers": {
    "adults": 2,
    "children": 1
  },
  "interests": ["food", "history", "nature"],
  "travel_style": "moderate",
  "context": {
    "weather_summary": "12-20°C, partly cloudy, low rain chance",
    "currency": "JPY",
    "language": "Japanese",
    "emergency_numbers": {
      "police": "110",
      "ambulance": "119"
    }
  }
}
```

## 三、LLM 期望输出 JSON Schema（核心参考）

```json
{
  "destination": {
    "name": "Tokyo",
    "country": "Japan"
  },
  "duration_days": 5,
  "start_date": "2026-04-15",
  "end_date": "2026-04-19",
  "days": [
    {
      "day": 1,
      "date": "2026-04-15",
      "theme": "Arrival & Shibuya",
      "morning": [
        {
          "time": "09:00",
          "name": "Arrive at Narita Airport",
          "description": "Clear immigration and collect luggage",
          "type": "transit",
          "duration_hours": 1.5,
          "cost": 0,
          "tips": "Purchase Suica card at airport"
        }
      ],
      "afternoon": [
        {
          "time": "13:00",
          "name": "Shibuya Crossing",
          "description": "Experience the world's busiest pedestrian crossing",
          "type": "attraction",
          "duration_hours": 1.0,
          "cost": 0,
          "location": {"name": "Shibuya Station"}
        }
      ],
      "evening": [
        {
          "time": "19:00",
          "name": "Dinner at Nonbei Yokocho",
          "description": "Traditional alley bars and izakayas",
          "type": "meal",
          "duration_hours": 1.5,
          "cost": 35
        }
      ],
      "meals": {
        "lunch": "Genki Sushi Shibuya",
        "dinner": "Nonbei Yokocho izakaya"
      },
      "transport": [
        {
          "from": "Narita Airport",
          "to": "Shibuya",
          "mode": "train",
          "duration_minutes": 80,
          "cost": 25,
          "notes": "Narita Express to Shibuya"
        }
      ],
      "estimated_cost": 150
    }
  ],
  "budget_breakdown": {
    "accommodation": {"min": 400, "max": 600},
    "food": {"min": 250, "max": 375},
    "activities": {"min": 200, "max": 300},
    "transport": {"min": 100, "max": 150},
    "miscellaneous": {"min": 50, "max": 75},
    "total": {"min": 1000, "max": 1500},
    "currency": "USD"
  },
  "packing_list": [
    "Passport & travel documents",
    "Comfortable walking shoes",
    "Compact umbrella",
    "Sunscreen SPF 50+"
  ],
  "cultural_tips": [
    "Bow slightly when greeting",
    "No tipping in restaurants",
    "Remove shoes before entering homes and some restaurants",
    "Carry cash — many places don't accept cards"
  ],
  "emergency_info": {
    "police": "110",
    "ambulance": "119",
    "embassy": "+81-3-3224-5000"
  }
}
```

## 四、System Prompt 设计要点（提取自 SKILL.md）

```
你是专业旅行规划助手。根据用户提供的目的地、天数、预算、兴趣，
生成详细的每日行程安排。

规则：
1. 每天分为 morning / afternoon / evening 三个时段
2. 每个时段安排 1-3 个活动，避免过度紧凑
3. 根据 travel_style 调整密度：relaxed=2个活动/天, moderate=3个, packed=5个
4. 活动类型包括：attraction, transit, meal, free-time, accommodation
5. 必须包含：当地餐饮推荐、交通方式、预估费用
6. 根据天气情况调整户外/室内活动比例
7. 输出严格的 JSON 格式，不要额外文字
8. budget_level 对应费用基准：budget=经济, mid-range=中等, luxury=高端

主题生成规则：
- Day 1: "Arrival & 城市中心探索"
- Day 2: "文化与历史"
- Day 3: "自然与户外"
- Day 4: "美食与本地市场"
- Day 5+: 根据 interests 动态调整
```

## 五、预算等级 → 日消费基准（用于 Prompt 约束）

| 等级 | 每人每天基准(USD) | 住宿占比 | 餐饮占比 | 活动占比 | 交通占比 |
|------|-------------------|----------|----------|----------|----------|
| budget | $50 | 40% | 25% | 20% | 10% |
| mid-range | $150 | 40% | 25% | 20% | 10% |
| luxury | $400 | 40% | 25% | 20% | 10% |

## 六、国家消费系数（用于调整预算）

高消费国(1.3x-1.9x)：瑞士、挪威、冰岛、丹麦、澳大利亚、英国、新加坡
中消费国(1.0x-1.2x)：日本、法国、德国、美国
低消费国(0.3x-0.5x)：泰国、越南、印尼、印度、墨西哥

## 七、紧急号码映射（嵌入输出）

| 国家 | Police | Ambulance |
|------|--------|-----------|
| Japan | 110 | 119 |
| US/Canada | 911 | 911 |
| UK | 999 | 999 |
| Australia | 000 | 000 |
| EU 多数国家 | 112 | 112 |
