# 参考：OpenClaw Tour Planner 后端 API 集成设计

> 来源：openclaw.tours-main/src/apis/*.ts + src/planners/budget.ts
> 用途：Backend Agent 设计 Service 层和外部 API 调用时参考
> 注意：参考 API 选型和数据流，代码需用 Java 重写

## 一、可用免费 API 汇总

### 1. Nominatim（地理编码）— 免费，无需 Key
| 项目 | 说明 |
|------|------|
| 接口 | `GET https://nominatim.openstreetmap.org/search` |
| 参数 | `q=城市名&format=json&limit=1&addressdetails=1` |
| 限速 | 1 req/sec（必须实现 rate limiter） |
| UA 头 | 必须设置 User-Agent 标识应用名称 |
| 返回 | lat, lon, display_name, address.country, boundingbox |

**Java 实现要点：**
- 使用 HttpURLConnection 或 OkHttp
- 必须实现 1100ms 间隔的 rate limiter
- 缓存结果（地理坐标变化极慢，可缓存 30 天）

### 2. Open-Meteo（天气预报）— 免费，无需 Key
| 项目 | 说明 |
|------|------|
| 接口 | `GET https://api.open-meteo.com/v1/forecast` |
| 参数 | `latitude=X&longitude=Y&daily=weathercode,temperature_2m_max,temperature_2m_min,precipitation_probability_max&timezone=auto&forecast_days=N` |
| 限速 | 宽松，无硬性限制 |
| 返回 | 每日最高/最低温、天气代码、降雨概率、湿度、风速 |
| 最大天数 | 16 天 |

**WMO 天气代码映射（关键）：**
```
0=晴, 1=大部晴, 2=多云, 3=阴
45=雾, 48=冰雾
51/53/55=小雨/中雨/大雨
61/63/65=小雨/中雨/大雨
71/73/75=小雪/中雪/大雪
80/81/82=小阵雨/中阵雨/暴阵雨
95/96/99=雷暴/雷暴+冰雹/雷暴+大冰雹
```

### 3. Wikivoyage（旅行攻略）— 免费，无需 Key
| 项目 | 说明 |
|------|------|
| 接口 | `GET https://en.wikivoyage.org/w/api.php` |
| 参数 | `action=query&titles=目的地&prop=extracts&explaintext=true&exsectionformat=plain&format=json&origin=*` |
| 限速 | 合理使用即可 |
| 返回 | 纯文本格式的 Wiki 页面内容 |

**解析逻辑（Java 实现参考）：**
- 用正则 `/\n==+\s*([^=]+?)\s*==+\n/` 按章节拆分
- 关键章节：`Understand`(概览), `See`(景点), `Do`(活动), `Respect`(文化), `Get around`(交通)
- 从 See/Do 章节按行提取景点（每行第一句为名称）
- 缓存 7 天

### 4. Visual Crossing（增强天气）— 免费 1000次/天，需 Key
| 项目 | 说明 |
|------|------|
| 接口 | `GET https://weather.visualcrossing.com/.../{lat},{lon}/next{N}days` |
| 参数 | `unitGroup=metric&key=API_KEY&contentType=json` |
| 用途 | Open-Meteo 的备选/补充方案 |

## 二、预算计算逻辑（budget.ts → Java Service）

```
每日每人基准 × 国家系数 = 调整后每人每天费用
住宿成本 = 调整后费用 × 40% × (1 + (人数-1) × 0.6)  // 多人合住摊薄
其他成本 = 调整后费用 × 60% × 人数
每日总成本 = 住宿成本 + 其他成本
行程总成本 = 每日总成本 × 天数 × (1 ± 20%浮动区间)

分类拆分（占总成本比例）：
- 住宿 40%
- 餐饮 25%
- 活动 20%
- 交通 10%
- 杂项 5%
```

## 三、数据获取流程（Service 层设计参考）

```
TripService.generateTrip(PlanRequest request):
  1. GeoService.resolveDestination(destination)
     → 调用 Nominatim API → 缓存 30 天
     → 返回 Destination{name, country, lat, lon, currency}

  2. 并行调用：
     a. WeatherService.getForecast(lat, lon, days)
        → 调用 Open-Meteo API → 缓存 1 小时
     b. GuideService.getGuide(destination)
        → 调用 Wikivoyage API → 缓存 7 天

  3. AIService.generateItinerary(request, destination, weather, guide)
     → 组装 Prompt → 调用 OpenAI Compatible API
     → 解析 JSON → 返回 Itinerary

  4. 存储到 MySQL → 返回完整 Itinerary
```

## 四、缓存策略参考

| 数据类型 | TTL | 理由 |
|----------|-----|------|
| 地理编码 | 30 天 | 城市坐标几乎不变 |
| Wikivoyage 攻略 | 7 天 | 攻略内容更新频率低 |
| 天气预报 | 1 小时 | 天气实时变化 |

**Java 实现建议：** 可用 ConcurrentHashMap 做内存缓存（简单场景），或用 Guava Cache / Caffeine。

## 五、容错降级策略

| 主服务失败 | 降级方案 | 最终兜底 |
|-----------|----------|----------|
| Nominatim | 无（必须解析坐标） | 返回错误提示用户输入更精确地址 |
| Open-Meteo | Visual Crossing | "天气数据暂不可用，请查看当地预报" |
| Wikivoyage | 无 | 使用通用城市模板 + LLM 知识 |
| AI API | 重试 3 次 | 返回错误，不生成空行程 |
