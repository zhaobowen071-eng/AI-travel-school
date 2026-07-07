# 参考：OpenClaw Tour Planner 前端输出格式

> 来源：openclaw.tours-main/src/utils/formatter.ts + SKILL.md
> 用途：Frontend Agent 设计 JSP 页面展示和导出格式时参考
> 注意：最终样式和交互由 Frontend Agent 设计

## 一、行程展示结构（JSP 页面参考）

```
┌──────────────────────────────────────────┐
│  🧭 5-Day Tokyo Itinerary               │
├──────────────────────────────────────────┤
│  ## Overview                             │
│  Destination: Tokyo, Japan              │
│  Dates: 15 April 2026 – 19 April 2026   │
│  Weather: 12–20°C, partly cloudy        │
│  Budget: $1,000 – $1,500                │
├──────────────────────────────────────────┤
│  ## Day 1 — 15 April · Arrival & Shibuya│
│  *Partly cloudy · 12–18°C · Rain 20%*  │
│                                          │
│  🌅 Morning                              │
│  - 09:00 Arrive at Narita (free)        │
│  - 12:00 Airport Express to Shibuya ($25)│
│                                          │
│  ☀️ Afternoon                            │
│  - 14:00 Shibuya Crossing (free)        │
│  - 16:00 Meiji Shrine walk (free)      │
│                                          │
│  🌙 Evening                              │
│  - 19:00 Dinner at Nonbei Yokocho ($35) │
│                                          │
│  Estimated daily spend: ~$150           │
│  ─────────────────────────────────────── │
│                                          │
│  ## Day 2 — 16 April · Culture & History│
│  ...                                     │
├──────────────────────────────────────────┤
│  ## 💰 Budget Breakdown                  │
│  | Category       | Min    | Max    |   │
│  | Accommodation  | $400   | $600   |   │
│  | Food & Drinks  | $250   | $375   |   │
│  | Activities     | $200   | $300   |   │
│  | Local Transport| $100   | $150   |   │
│  | Miscellaneous  | $50    | $75    |   │
│  | **Total**      | $1,000 | $1,500 |   │
├──────────────────────────────────────────┤
│  ## 🎒 Packing List                      │
│  - Passport & travel documents          │
│  - Comfortable walking shoes            │
│  - Compact umbrella                     │
│  ...                                     │
├──────────────────────────────────────────┤
│  ## 🌏 Cultural Tips                     │
│  - Bow slightly when greeting           │
│  - No tipping in restaurants            │
│  ...                                     │
├──────────────────────────────────────────┤
│  ## 🆘 Emergency Numbers                 │
│  - Police: 110                          │
│  - Ambulance: 119                       │
└──────────────────────────────────────────┘
```

## 二、天气展示格式

```
🌤️ Weather Forecast — Tokyo
12–20°C, partly cloudy, 2 day(s) with rain likely

| Date       | High | Low | Conditions    | Rain% |
|------------|------|-----|---------------|-------|
| 2026-04-15 | 18°C | 12°C| Partly cloudy | 20%   |
| 2026-04-16 | 20°C | 14°C| Clear sky     | 5%    |
| 2026-04-17 | 16°C | 11°C| Light rain    | 65%   |
```

## 三、单个活动展示格式

```
- **09:00** Arrive at Narita Airport _(free)_
- **12:00** Airport Express to Shibuya _(~$25)_
- **19:00** Dinner at Nonbei Yokocho _(~$35)_ _(Traditional alley bars and izakayas)_
```

即：`时间 + 名称 + (费用) + (可选小贴士)`

## 四、预算表格格式

```
## 💰 Budget Breakdown

| Category | Min | Max |
|----------|-----|-----|
| Accommodation | $400 | $600 |
| Food & Drinks | $250 | $375 |
| Activities | $200 | $300 |
| Local Transport | $100 | $150 |
| Miscellaneous | $50 | $75 |
| **Total** | **$1,000** | **$1,500** |

_Estimates in USD. Flights not included._
```

## 五、导出文本格式（行程导出功能）

导出时将 Markdown 格式直接写入 .txt 文件，保留：
- 总览信息
- 每日安排（Day 1 / Day 2 / ...）
- 早/中/晚时段分组
- 预算明细
- 打包清单
- 文化提示
- 紧急号码

前端提供"导出"按钮 → 调用后端生成文本 → 浏览器下载。

## 六、行程编辑页面结构

```
┌──────────────────────────────────────────┐
│  Edit Trip: 5-Day Tokyo Adventure       │
├──────────────────────────────────────────┤
│  Day [1▼]  Theme: [Arrival & Shibuya___]│
│                                          │
│  Morning:                                │
│  ┌──────────────────────────────────┐    │
│  │ Time: [09:00]                     │    │
│  │ Name: [Arrive at Narita Airport] │    │
│  │ Desc: [Clear immigration...]     │    │
│  │ Cost: [0]  Type: [transit▼]     │    │
│  │ [Delete] [Move Up] [Move Down]   │    │
│  └──────────────────────────────────┘    │
│  [+ Add Activity]                        │
│                                          │
│  Afternoon: ...                          │
│  Evening: ...                            │
│                                          │
│  [+ Add Day]  [Save Changes]  [Cancel]  │
└──────────────────────────────────────────┘
```

## 七、攻略展示页面结构

```
┌──────────────────────────────────────────┐
│  🌍 Tokyo Travel Guide                   │
├──────────────────────────────────────────┤
│  ## Overview                             │
│  Tokyo is Japan's bustling capital...   │
│                                          │
│  ## Top Attractions                      │
│  - **Senso-ji Temple** — Tokyo's oldest │
│  - **Meiji Shrine** — Serene forest... │
│  - **Tsukiji Outer Market** — Food...  │
│  ...                                     │
│                                          │
│  ## Cultural Tips                        │
│  - Bow slightly when greeting           │
│  - No tipping required                  │
│  ...                                     │
│                                          │
│  ## Practical Info                       │
│  Getting around: Tokyo has one of the...│
└──────────────────────────────────────────┘
```
