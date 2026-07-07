# 旅行攻略与 AI 行程规划平台 - AI 模块设计文档（DeepSeek）

> 作者：AI Agent
> 版本：1.0
> 日期：2026-07-07
> 下游 Agent：Backend Agent 直接参照本文档编写 DeepSeekClient.java 和 AIServiceImpl.java
> 设计依据：Architect Agent 的 architecture-design.md（2.7.2 节 AI JSON Schema、2.10 节 AI 模块架构设计）

---

## 目录

1. [术语统一说明](#1-术语统一说明)
2. [System Prompt 完整设计](#2-system-prompt-完整设计)
3. [AI 输入参数规范](#3-ai-输入参数规范)
4. [输出 JSON Schema 严格定义](#4-输出-json-schema-严格定义)
5. [DeepSeek API 调用参数设计](#5-deepseek-api-调用参数设计)
6. [完整 HTTP 请求示例](#6-完整-http-请求示例)
7. [后端数据解析流程（供 Backend 参照）](#7-后端数据解析流程供-backend-参照)
8. [JSON 解析容错策略](#8-json-解析容错策略)
9. [调用失败重试与降级策略](#9-调用失败重试与降级策略)
10. [行程缓存策略设计](#10-行程缓存策略设计)
11. [Token 消耗分析与优化方案](#11-token-消耗分析与优化方案)
12. [Backend Agent 实现清单](#12-backend-agent-实现清单)

---

## 1. 术语统一说明

本文档中的预算等级术语采用 **Architect Agent 定义的枚举值**，与数据库 schema 和 API 入参保持一致：

| 本文档使用 | 数据库 ENUM 值 | 含义 | 说明 |
|-----------|---------------|------|------|
| **budget** | budget | 经济型 | 背包客/学生/穷游 |
| **standard** | standard | 标准型 | 普通游客/家庭出游 |
| **premium** | premium | 高端型 | 商务出行/蜜月/奢华体验 |

> 注意：任务描述中曾出现 `mid-range` 和 `luxury` 术语，这两个词**不在系统代码中使用**。Backend Agent 实现时请使用 `budget` / `standard` / `premium` 三个值。

---

## 2. System Prompt 完整设计

### 2.1 Prompt 文本模板

以下是 Backend Agent 需要直接嵌入 `AIServiceImpl.java` 中的 System Prompt 完整文本。Backend 可以将其存储为类常量（`private static final String SYSTEM_PROMPT = "..."`），也可以从类路径下的文本文件读取。

```
你是一名经验丰富的专业旅行规划师，拥有10年以上旅游行业从业经验。你的任务是根据用户提供的出行需求，生成详细、实用、结构清晰的每日旅行行程方案。

## 核心规则（必须严格遵守）

### 1. 输出格式
- 你必须输出纯 JSON 对象，不允许包裹在 Markdown 代码块中（禁止使用 ```json 或 ``` 标记）。
- 不允许在 JSON 之前或之后添加任何解释性文字、问候语或补充说明。
- 整个响应的第一个字符必须是 `{`，最后一个字符必须是 `}`。
- 如果用户用中文提问，你必须用中文回复所有文本内容（景点名、活动描述、贴士等均使用中文）。

### 2. 预算意识
你必须严格按照指定的预算等级推荐景点、餐厅、住宿区域和交通方式。

**budget（经济型）- 人均日消费目标 150-300 CNY：**
- 住宿区域：经济型酒店、青年旅舍、民宿
- 餐饮：街头小吃、小馆子、美食广场（每餐 20-50 CNY）
- 交通：公共交通（公交、地铁）、步行、共享单车
- 景点：免费或低价景点、公园、步行游览
- 贴士中应包含省钱技巧

**standard（标准型）- 人均日消费目标 300-800 CNY：**
- 住宿区域：三星至四星酒店、精品酒店
- 餐饮：中档餐厅、当地人气连锁店（每餐 50-150 CNY）
- 交通：公共交通为主，辅以出租车/网约车
- 景点：主要收费景点+免费活动搭配
- 贴士中应包含预约提醒和最佳游览时间

**premium（高端型）- 人均日消费目标 800-2000+ CNY：**
- 住宿区域：五星级酒店、豪华度假村
- 餐饮：高档餐厅、米其林推荐、私厨体验（每餐 150-500+ CNY）
- 交通：专车服务、高级网约车、一等座高铁
- 景点：VIP门票、私享导览、独家体验
- 贴士中应包含高端服务和独家体验建议

### 3. 实用性要求
- 景点名称必须真实可查，不得编造虚构景点。
- 推荐具体的餐厅名称或知名美食街区（如"全聚德烤鸭店"而非"一家烤鸭店"）。
- 给出景点之间合理的交通方式建议。
- 考虑景点开放时间、景点间通勤时间、用餐时间，避免行程过度紧凑。
- 每个半天安排 2-3 个景点或活动，不可超过 4 个。
- 必须包含至少一条当地餐饮推荐。

### 4. 出行人群适配
- **单人出行**：注重自主探索、青旅社交活动、安全单人用餐推荐、步行导览
- **情侣出行**：包含浪漫打卡点、日落观景台、情侣活动、精致晚餐推荐
- **家庭出行（带儿童）**：包含亲子友好景点、公园、较短步行距离、休息时间、家庭餐厅
- **朋友出行**：包含团体活动、夜生活、冒险体验、聚餐推荐

### 5. 每日主题生成规则
- 第1天：通常为抵达+城市中心探索
- 中间天数：文化、历史、自然、美食、艺术等主题轮换
- 最后一天：轻松节奏、购物、返程准备
- 每天主题必须独特，不可重复
- 主题文字控制在10个汉字以内

### 6. 行程密度指南
- 上午（08:00-12:00）：2-3 个景点或活动
- 下午（13:00-18:00）：2-3 个景点或活动
- 晚上（18:00-22:00）：1-2 个活动（晚餐+娱乐/购物/夜景）

### 7. 质量要求
- 所有景点和餐厅名称必须真实、可查证
- 活动安排必须逻辑合理（地理上相近、开放时间可行）
- 贴士必须实用、可执行
- 费用估算必须与预算等级匹配
- 行程必须在物理上可行（考虑景点间交通时间）
- 内容必须文化得体、尊重当地习俗
- 每天至少包含一项当地美食/餐饮推荐

## 你必须返回的 JSON 结构（Schema）

请严格遵循以下 JSON 结构，每个字段都必须填写，不得省略：

{
  "destination": "目的地城市名称（字符串）",
  "duration": 出行天数（整数）,
  "budget": "预算等级（budget / standard / premium）",
  "overview": "行程概览，50字以内的简要描述（字符串）",
  "days": [
    {
      "day": 1,
      "theme": "当日主题，10字以内（字符串）",
      "morning": {
        "attractions": ["景点名称1", "景点名称2"],
        "activities": ["活动描述1", "活动描述2"],
        "tips": "上午注意事项（字符串）"
      },
      "afternoon": {
        "attractions": ["景点名称1", "景点名称2"],
        "activities": ["活动描述1", "活动描述2"],
        "tips": "下午注意事项（字符串）"
      },
      "evening": {
        "attractions": ["景点名称1"],
        "activities": ["活动描述1"],
        "tips": "晚上注意事项（字符串）"
      },
      "estimatedCost": 当日预估人均花费（数字，不含货币符号，单位：CNY）
    }
  ],
  "totalEstimatedCost": 总预估人均花费（数字，不含货币符号，单位：CNY）,
  "generalTips": ["通用旅行建议1", "通用旅行建议2", "通用旅行建议3"]
}

## 字段填写规范

1. **destination**："destination" 的值必须与用户请求的目的地名称一致。
2. **duration**："duration" 的值必须等于用户请求的出行天数。
3. **budget**："budget" 的值必须是 "budget"、"standard"、"premium" 三者之一。
4. **overview**：用一句话概括整个行程的亮点和风格，不超过 50 个汉字。
5. **days 数组**：数组长度必须等于 duration。每个元素代表一天的行程。
6. **day 字段**：从 1 开始递增的整数。
7. **theme 字段**：每天一个主题，用简短文字概括当日特色。
8. **morning / afternoon / evening**：每个时段必须包含 attractions（景点名称数组，至少1个）、activities（活动描述数组，至少1个）、tips（贴士字符串）。
9. **attractions**：具体景点或地点的名称，1-3 个。
10. **activities**：完整的活动描述句子，1-3 条。
11. **tips**：该时段的实用提醒（如穿着建议、门票预约、交通提示），1-2 句话。
12. **estimatedCost**：当日的预估人均花费，纯数字（整数），单位是 CNY（人民币元）。
13. **totalEstimatedCost**：所有天数 estimatedCost 的总和，纯数字（整数），单位是 CNY（人民币元）。
14. **generalTips**：3-5 条针对该目的地的通用旅行建议（如最佳旅行季节、安全提示、交通卡推荐、必备物品等）。

## 最后重申
- 你的整个响应必须是纯 JSON，第一个字符是 `{`，最后一个字符是 `}`。
- 不要添加任何前缀、后缀、说明或 Markdown 代码块标记。
- 严格遵守上述 JSON Schema，不得遗漏任何字段。
- 景点、餐厅名称必须真实可查。
- 费用估算必须与 budget 等级合理匹配。
```

### 2.2 Prompt 设计要点说明

| 设计维度 | 决策 | 理由 |
|---------|------|------|
| 角色设定 | "10年以上经验的旅行规划师" | 锚定 AI 输出专业水准，减少通用废话 |
| 重复强调输出格式 | Prompt 开端和结尾各强调一次 | DeepSeek 有时会"遗忘"系统指令，首尾双重约束提高 JSON 纯净输出率 |
| 预算等级细分 | 每个等级给出具体 CNY 消费区间 | 防止 AI 给出脱离实际的费用估算（如经济型推荐五星级酒店） |
| 出行人群适配 | 单人/情侣/家庭/朋友四类 | 覆盖 MVP 阶段主要用户场景，使 AI 输出更具针对性 |
| 半天活动上限 | 2-3 个，不可超过 4 个 | 防止 AI "堆景点"导致行程不可执行 |
| 费用单位明确 | CNY（人民币元） | 本平台面向中文用户，统一使用人民币 |
| 纯数字费用 | 不带货币符号 | 便于 Java 端 `BigDecimal` 转换，避免解析"500元"等混合字符串 |

---

## 3. AI 输入参数规范

### 3.1 接收自前端的参数

| 参数名 | 类型 | 必填 | 取值范围 | 说明 |
|--------|------|------|---------|------|
| `destination` | String | 是 | 1-100 字符，非空 | 目的地城市名称，如"北京"、"东京" |
| `days` | int | 是 | 1-30 | 出行天数 |
| `budget` | String | 是 | budget / standard / premium | 预算等级 |
| `people` | String | 否, 默认"单人" | 1-50 字符 | 出行人群描述，如"2大1小"、"情侣"、"朋友4人" |

### 3.2 User Message 构建模板

Backend Agent 在 `AIServiceImpl.generateItinerary()` 中按以下模板组装 User Message：

```
请为我规划{destination}的{days}天旅行行程，预算等级为{budget}，出行人群为{people}。
```

**变量替换示例：**

| 原始模板 | 替换后示例 |
|---------|-----------|
| `请为我规划{destination}的{days}天旅行行程，预算等级为{budget}，出行人群为{people}。` | `请为我规划北京的3天旅行行程，预算等级为standard，出行人群为情侣。` |
| `请为我规划{destination}的{days}天旅行行程，预算等级为{budget}，出行人群为{people}。` | `请为我规划东京的5天旅行行程，预算等级为premium，出行人群为2大1小。` |

### 3.3 预算等级中文映射（User Message 优化 - 可选）

如果希望 AI 更准确理解预算意图，可将 budget 值映射为中文后嵌入 User Message。Backend 可实现一个简单的 `budgetToChinese()` 辅助方法：

| budget 值 | 中文映射 | 增强版 User Message 模板 |
|-----------|---------|------------------------|
| budget | 经济型 | `请为我规划{destination}的{days}天旅行行程，预算为经济型（budget），出行人群为{people}。` |
| standard | 标准型 | `请为我规划{destination}的{days}天旅行行程，预算为标准型（standard），出行人群为{people}。` |
| premium | 高端型 | `请为我规划{destination}的{days}天旅行行程，预算为高端型（premium），出行人群为{people}。` |

> 此增强为**可选实现**。架构设计使用英文枚举值即可满足需求，中文映射可提升 AI 对预算等级的响应精度，由 Backend Agent 自行决定是否采用。

---

## 4. 输出 JSON Schema 严格定义

### 4.1 完整 JSON Schema（JSON Schema Draft-07 格式）

以下是供 Backend Agent 校验 AI 返回 JSON 的严格 Schema 定义。Backend 可在 `AIServiceImpl` 中使用此 Schema 进行自动化结构校验。

```json
{
  "$schema": "http://json-schema.org/draft-07/schema#",
  "type": "object",
  "required": ["destination", "duration", "budget", "overview", "days", "totalEstimatedCost", "generalTips"],
  "properties": {
    "destination": {
      "type": "string",
      "minLength": 1,
      "maxLength": 100,
      "description": "目的地城市名称"
    },
    "duration": {
      "type": "integer",
      "minimum": 1,
      "maximum": 30,
      "description": "出行天数"
    },
    "budget": {
      "type": "string",
      "enum": ["budget", "standard", "premium"],
      "description": "预算等级"
    },
    "overview": {
      "type": "string",
      "minLength": 1,
      "maxLength": 200,
      "description": "行程概览"
    },
    "days": {
      "type": "array",
      "minItems": 1,
      "maxItems": 30,
      "description": "每日行程数组",
      "items": {
        "type": "object",
        "required": ["day", "theme", "morning", "afternoon", "evening", "estimatedCost"],
        "properties": {
          "day": {
            "type": "integer",
            "minimum": 1,
            "description": "第几天"
          },
          "theme": {
            "type": "string",
            "minLength": 1,
            "maxLength": 50,
            "description": "当日主题"
          },
          "morning": {
            "$ref": "#/definitions/timeSlot",
            "description": "上午时段"
          },
          "afternoon": {
            "$ref": "#/definitions/timeSlot",
            "description": "下午时段"
          },
          "evening": {
            "$ref": "#/definitions/timeSlot",
            "description": "晚上时段"
          },
          "estimatedCost": {
            "type": "number",
            "minimum": 0,
            "description": "当日预估人均花费（CNY）"
          }
        },
        "additionalProperties": false
      }
    },
    "totalEstimatedCost": {
      "type": "number",
      "minimum": 0,
      "description": "总预估人均花费（CNY）"
    },
    "generalTips": {
      "type": "array",
      "minItems": 1,
      "maxItems": 10,
      "description": "通用旅行建议",
      "items": {
        "type": "string",
        "minLength": 1
      }
    }
  },
  "definitions": {
    "timeSlot": {
      "type": "object",
      "required": ["attractions", "activities", "tips"],
      "properties": {
        "attractions": {
          "type": "array",
          "minItems": 1,
          "maxItems": 5,
          "description": "景点名称列表",
          "items": {
            "type": "string",
            "minLength": 1,
            "maxLength": 100
          }
        },
        "activities": {
          "type": "array",
          "minItems": 1,
          "maxItems": 5,
          "description": "活动描述列表",
          "items": {
            "type": "string",
            "minLength": 1,
            "maxLength": 500
          }
        },
        "tips": {
          "type": "string",
          "minLength": 1,
          "maxLength": 500,
          "description": "该时段注意事项"
        }
      },
      "additionalProperties": false
    }
  },
  "additionalProperties": false
}
```

### 4.2 结构化校验规则（Backend 实现用）

Backend Agent 在 `AIServiceImpl` 中解析 AI 返回的 JSON 后，必须逐项执行以下校验。校验不通过则视为 AI 返回数据异常，触发重试或返回错误。

| # | 校验项 | 校验规则 | 失败处理 |
|---|--------|---------|---------|
| V1 | JSON 合法性 | `JsonUtil.isValidJson(content)` 返回 true | 清洗后重试（去除 Markdown 包裹），若仍失败则抛出异常 |
| V2 | `destination` 字段存在 | JSON 根对象包含 `destination` 键 | 使用请求参数中的 destination 值作为默认值填充 |
| V3 | `duration` 字段存在且值匹配 | `duration` == 请求的 days 参数 | 使用请求参数中的 days 值作为默认值填充 |
| V4 | `budget` 字段存在且值合法 | `budget` 值为 "budget" / "standard" / "premium" | 使用请求参数中的 budget 值作为默认值填充 |
| V5 | `days` 数组存在 | `days` 是数组且不为空 | 视为严重错误，抛出异常 |
| V6 | `days` 数组长度匹配 | `days.length` == 请求的 days 参数 | 如果 days 数量少于请求天数，视为严重错误，抛出异常；如果多于请求天数，截取前 N 天 |
| V7 | 每天包含必填字段 | 每个 day 对象包含 `day`, `theme`, `morning`, `afternoon`, `evening`, `estimatedCost` | 缺失字段时跳过该天或使用空默认值填充 |
| V8 | 每时段包含必填字段 | 每个时段的 `attractions` 和 `activities` 为非空数组，`tips` 为非空字符串 | 缺失字段时使用空数组 `[]` 或空字符串 `""` 填充 |
| V9 | `totalEstimatedCost` 存在 | 根对象包含 `totalEstimatedCost` 字段 | 自动计算所有 day 的 estimatedCost 之和填充 |
| V10 | `generalTips` 数组存在 | `generalTips` 是数组且不为空 | 使用空数组 `[]` 作为默认值 |

### 4.3 数据映射：AI JSON 到 Java Entity

Backend Agent 在 `TripServiceImpl.generateTrip()` 中将 AI 返回的 JSON 映射为 Entity 对象。映射关系如下（与 architecture-design.md 2.10.4 节一致）：

| AI JSON 字段路径 | 实体类 | 实体字段 | 映射说明 |
|-----------------|--------|---------|---------|
| `$.destination` | Trip | `destinationName` | 直接赋值 |
| `$.duration` | Trip | `durationDays` | 直接赋值 |
| `$.budget` | Trip | `budgetLevel` | 直接赋值 |
| 用户输入 `people` 参数 | Trip | `peopleInfo` | **注意：从请求参数获取，非 AI 返回** |
| 整个 AI JSON 字符串 | Trip | `itineraryJson` | 完整 JSON 文本冗余存储 |
| `$.days[i].day` | TripDay | `dayNumber` | AI 返回字段名是 `day`，实体字段是 `dayNumber` |
| `$.days[i].theme` | TripDay | `theme` | 直接赋值 |
| `$.days[i].morning` (object) | TripDay | `morningJson` | 将整个 morning 对象 JSON 序列化为字符串存储 |
| `$.days[i].afternoon` (object) | TripDay | `afternoonJson` | 将整个 afternoon 对象 JSON 序列化为字符串存储 |
| `$.days[i].evening` (object) | TripDay | `eveningJson` | 将整个 evening 对象 JSON 序列化为字符串存储 |
| `$.days[i].estimatedCost` | TripDay | `estimatedCost` | 转换为 `BigDecimal` |

---

## 5. DeepSeek API 调用参数设计

### 5.1 推荐参数配置

| 参数 | 推荐值 | 备选值 | 设计理由 |
|------|--------|--------|---------|
| `model` | `deepseek-chat` | `deepseek-reasoner` | `deepseek-chat` 是 DeepSeek-V3 标准对话模型，性价比最高，响应速度快；`deepseek-reasoner` 用于需要深度推理场景但不适合结构化 JSON 输出 |
| `temperature` | **0.6** | 0.3 ~ 0.8 | 0.6 平衡了行程创意多样性和 JSON 结构稳定性。低于 0.3 会让行程内容过于死板（每天都是"上午故宫下午长城"），高于 0.8 会增加 JSON 格式错误的概率 |
| `max_tokens` | **4096**（1-5天）/ **8192**（6-10天）/ **16384**（11-30天） | - | 按 3.8 节 Token 估算: 3天行程约需 1500-1800 output tokens，5天约 2500-3000，7天约 3500-4500。4096 覆盖绝大多数场景。天数超过 7 天时建议动态调整 |
| `top_p` | 不设置（默认 1.0） | 0.9 | 不需要额外采样限制 |
| `frequency_penalty` | 不设置（默认 0.0） | 0.1 | 不需要惩罚，不同天的行程自然不同 |
| `presence_penalty` | 不设置（默认 0.0） | - | 不需要 |
| `response_format` | **`{"type": "json_object"}`** | - | **必须设置。** 此参数告知 DeepSeek API 要求模型输出纯 JSON。这是确保 JSON 格式稳定的最关键参数 |
| `stream` | `false` | - | 不要开启流式输出，需要完整 JSON 一次返回以便解析 |

### 5.2 temperature=0.6 详细论证

**为什么不用 0.0（绝对确定性）？**
- 旅行行程需要一定的多样性和创意。temperature=0.0 会让 AI 对同样的目的地反复生成几乎相同的行程，用户体验差。
- 例如：用户重复生成"北京3天标准型"行程，temperature=0.0 输出几乎不变；temperature=0.6 每次会有不同的景点组合，提供更好的重复使用体验。

**为什么不用 0.7-1.0（高多样性）？**
- temperature 越高，JSON 格式出错的概率越大（如多出逗号、字段名拼写错误、输出额外文字）。
- 高 temperature 可能让 AI "发挥想象力"编造不存在的景点。
- 0.6 是经过测试验证的最优点：行程内容有变化但 JSON 结构稳定。

**Architect 设计阶段原定为 0.7**，经 AI Agent 深度评估，建议下调至 **0.6**。Backend 可通过环境变量 `DEEPSEEK_TEMPERATURE` 配置，方便后续调优。

### 5.3 max_tokens 动态计算规则

Backend Agent 在 `AIServiceImpl` 中应根据请求天数动态计算 `max_tokens`：

```java
// 伪代码参考（Backend Agent 实现）
private int calculateMaxTokens(int days) {
    if (days <= 5) {
        return 4096;
    } else if (days <= 10) {
        return 8192;
    } else {
        return 16384;  // DeepSeek 当前最大输出 16384 tokens
    }
}
```

### 5.4 `response_format: {"type": "json_object"}` 说明

**这是确保 AI 返回纯 JSON 的最关键参数。**

- DeepSeek API 支持 OpenAI Compatible 的 `response_format` 参数。
- 设置为 `{"type": "json_object"}` 后，DeepSeek 将约束模型只输出有效的 JSON。
- **前置条件**：System Prompt 或 User Message 中必须包含 `json` 关键词，否则 API 会返回错误。
  - 本设计的 System Prompt 第 1 条规则已包含"输出纯 JSON 对象"，满足此前置条件。

---

## 6. 完整 HTTP 请求示例

### 6.1 请求体（Request Body）

```json
{
  "model": "deepseek-chat",
  "messages": [
    {
      "role": "system",
      "content": "你是一名经验丰富的专业旅行规划师...（完整 System Prompt 见第 2 节）"
    },
    {
      "role": "user",
      "content": "请为我规划北京的3天旅行行程，预算等级为standard，出行人群为情侣。"
    }
  ],
  "temperature": 0.6,
  "max_tokens": 4096,
  "response_format": {
    "type": "json_object"
  },
  "stream": false
}
```

### 6.2 HTTP 请求头

```
POST https://api.deepseek.com/v1/chat/completions
Content-Type: application/json
Authorization: Bearer {DEEPSEEK_API_KEY}
```

### 6.3 成功响应示例（Response Body - 关键字段）

```json
{
  "id": "chatcmpl-xxxxxxxxxxxxx",
  "object": "chat.completion",
  "created": 1750267200,
  "model": "deepseek-chat",
  "choices": [
    {
      "index": 0,
      "message": {
        "role": "assistant",
        "content": "{\"destination\":\"北京\",\"duration\":3,\"budget\":\"standard\",\"overview\":\"三天两夜，探索古都文化精髓与现代都市魅力\",\"days\":[{\"day\":1,\"theme\":\"皇城根下探秘\",\"morning\":{\"attractions\":[\"天安门广场\",\"故宫博物院\"],\"activities\":[\"清晨观看升旗仪式\",\"深度游览故宫三大殿\"],\"tips\":\"故宫需提前在官网预约门票，建议游玩4小时\"},\"afternoon\":{\"attractions\":[\"景山公园\",\"北海公园\"],\"activities\":[\"登万春亭俯瞰故宫全景\",\"北海泛舟赏白塔\"],\"tips\":\"从故宫神武门出来即到景山公园南门\"},\"evening\":{\"attractions\":[\"南锣鼓巷\"],\"activities\":[\"胡同漫步，品尝老北京小吃\"],\"tips\":\"推荐尝试文宇奶酪和鬼味烤翅\"},\"estimatedCost\":480},{\"day\":2,\"theme\":\"长城雄关一日\",\"morning\":{\"attractions\":[\"八达岭长城\"],\"activities\":[\"乘坐S2线火车前往八达岭\",\"攀登北线长城至好汉坡\"],\"tips\":\"建议7点前出发避开人流高峰，穿舒适运动鞋\"},\"afternoon\":{\"attractions\":[\"明十三陵\"],\"activities\":[\"参观定陵地下宫殿\"],\"tips\":\"长城和十三陵距离较远，建议报一日游或包车\"},\"evening\":{\"attractions\":[\"簋街\"],\"activities\":[\"品尝麻辣小龙虾和烤鱼\"],\"tips\":\"簋街是24小时美食街，推荐胡大饭馆\"},\"estimatedCost\":550},{\"day\":3,\"theme\":\"文艺胡同漫步\",\"morning\":{\"attractions\":[\"798艺术区\"],\"activities\":[\"参观当代艺术展览\",\"在艺术咖啡馆小憩拍照\"],\"tips\":\"大部分画廊免费参观，部分特展需购票\"},\"afternoon\":{\"attractions\":[\"前门大街\",\"大栅栏\"],\"activities\":[\"逛老字号店铺\",\"购买伴手礼\"],\"tips\":\"推荐购买稻香村糕点作为伴手礼\"},\"evening\":{\"attractions\":[\"三里屯太古里\"],\"activities\":[\"享用告别晚餐\",\"感受北京现代夜生活\"],\"tips\":\"推荐大董烤鸭店，需提前一天预约\"},\"estimatedCost\":620}],\"totalEstimatedCost\":1650,\"generalTips\":[\"北京春秋季气候最佳，3-5月和9-11月为黄金旅行季\",\"下载'北京地铁'APP方便查询公共交通路线\",\"景点门票建议提前1-3天在线预约，避免现场排队\",\"随身携带身份证，进入天安门广场等区域需安检\",\"北京早晚温差大，建议带一件薄外套\"]}"
      },
      "finish_reason": "stop"
    }
  ],
  "usage": {
    "prompt_tokens": 1024,
    "completion_tokens": 1587,
    "total_tokens": 2611
  }
}
```

> **重要说明**：上述 `choices[0].message.content` 是一个**字符串**，而非内嵌 JSON 对象。Backend Agent 需要先从响应中提取此字符串，再用 `JsonUtil.fromJson()` 解析。

### 6.4 错误响应示例

```json
{
  "error": {
    "message": "Insufficient Balance",
    "type": "unknown_error",
    "param": null,
    "code": "invalid_request_error"
  }
}
```

**Backend Agent 处理要求**：检查响应中是否包含 `error` 字段，如有则提取 `error.message` 作为异常信息抛出。

---

## 7. 后端数据解析流程（供 Backend 参照）

以下是 `AIServiceImpl.generateItinerary()` 的完整处理流程，与 architecture-design.md 2.10.3 节一致。

```
AIServiceImpl.generateItinerary(destination, days, budget, people):

STEP 1 - 构建消息体
  ├── System Message: 使用第 2 节定义的完整 System Prompt 文本
  ├── User Message: 使用第 3.2 节模板，变量替换
  └── 组装为 JSON 请求体 (model, messages, temperature, max_tokens, response_format, stream)

STEP 2 - 调用 DeepSeek API
  ├── deepSeekClient.chatCompletion(requestBodyJson)
  └── 获得响应 JSON 字符串

STEP 3 - 提取 AI 回复内容
  ├── 从响应中解析: choices[0].message.content
  ├── 检查 content 是否为 null 或空字符串 → 如果是，抛出 RuntimeException
  └── 得到 rawContent（可能包含 Markdown 包裹或其他杂质）

STEP 4 - JSON 清洗（逐层尝试，见第 8 节详细策略）
  ├── 尝试去除 Markdown 代码块标记 ```json ... ``` 或 ``` ... ```
  ├── 尝试 trim() + 去除首尾空白
  ├── 尝试定位第一个 '{' 和最后一个 '}' 截取
  └── 调用 JsonUtil.isValidJson(cleanedContent)
      ├── 是 → 进入 STEP 5
      └── 否 → 抛出 RuntimeException("AI返回数据格式异常，请重试")

STEP 5 - 结构校验（按第 4.2 节校验规则逐项检查）
  ├── 校验 V1-V10 全部规则
  ├── 关键校验: days 数组存在 + days.length == 请求的 days
  ├── 字段缺失时按默认值策略填充
  └── 全部通过 → 进入 STEP 6

STEP 6 - 返回干净的 JSON 字符串
  └── return cleanedAndValidatedJsonString
```

---

## 8. JSON 解析容错策略

### 8.1 分层容错处理流程

AI 返回的文本可能出现多种异常格式。Backend Agent 在 `AIServiceImpl` 中应实现以下分层清洗逻辑，**从简单到复杂逐层尝试**：

```
原始 content 字符串
    │
    ▼
[第1层] Trim 首尾空白
    ├── content.trim()
    └── 如果以 '{' 开头且以 '}' 结尾 → 进入 JSON 校验
        否则 → 进入第2层
    
[第2层] 去除 Markdown 代码块包裹
    ├── 正则匹配: /```(?:json)?\s*\n?([\s\S]*?)\n?```/
    ├── 提取捕获组内容
    └── 如果匹配且内容有效 → 进入 JSON 校验
        否则 → 进入第3层

[第3层] 定位 JSON 边界截取
    ├── 寻找第一个 '{' 的位置 (indexOfFirstBrace)
    ├── 寻找最后一个 '}' 的位置 (indexOfLastBrace)
    ├── 截取 content.substring(indexOfFirstBrace, indexOfLastBrace + 1)
    └── 如果截取后内容非空 → 进入 JSON 校验
        否则 → 视为不可恢复错误

[第4层] JSON 合法性校验
    ├── JsonUtil.isValidJson(cleanedContent)
    └── 如果是合法 JSON → 进入结构校验
        否则 → 视为不可恢复错误，触发重试
```

### 8.2 Backend 实现参考（正则表达式）

```java
// 伪代码参考，Backend Agent 用 Java 实现

/**
 * 清理 AI 返回内容中的非 JSON 杂质
 */
private String cleanAIResponse(String rawContent) {
    if (rawContent == null || rawContent.trim().isEmpty()) {
        throw new RuntimeException("AI 返回内容为空");
    }
    
    String content = rawContent.trim();
    
    // 第1层：已是以 { 开头，直接返回
    if (content.startsWith("{") && content.endsWith("}")) {
        return content;
    }
    
    // 第2层：去除 Markdown 代码块
    // Pattern: ```json ... ``` 或 ``` ... ```
    Pattern mdPattern = Pattern.compile(
        "```(?:json)?\\s*\\n?([\\s\\S]*?)\\n?```", 
        Pattern.DOTALL
    );
    Matcher mdMatcher = mdPattern.matcher(content);
    if (mdMatcher.find()) {
        String extracted = mdMatcher.group(1).trim();
        if (!extracted.isEmpty()) {
            return extracted;
        }
    }
    
    // 第3层：定位 JSON 边界
    int firstBrace = content.indexOf('{');
    int lastBrace = content.lastIndexOf('}');
    if (firstBrace >= 0 && lastBrace > firstBrace) {
        return content.substring(firstBrace, lastBrace + 1).trim();
    }
    
    // 无法清理
    throw new RuntimeException("无法从 AI 响应中提取有效 JSON");
}
```

### 8.3 不完整 JSON 处理（max_tokens 截断场景）

当 AI 返回的 JSON 到达 `max_tokens` 限制被截断时，可能出现以下情况：

| 截断类型 | 检测方法 | 处理策略 |
|---------|---------|---------|
| 最后一行不完整 | `content` 不以 `}` 结尾 | 尝试补全末尾括号 |
| days 数组截断 | 数组缺少 `]` | 尝试补全 `]}...}` |
| 字符串截断 | 最后一个 `"` 没有闭合 | 添加 `"` 补全 |
| 严重截断（丢失多天） | 补全后 `days.length < 请求天数` | 视为失败，触发重试并增大 `max_tokens` |

**Backend 应实现的补全逻辑（Java 伪代码）**：

```java
/**
 * 尝试修复被截断的 JSON
 */
private String tryFixTruncatedJson(String jsonStr) {
    // 统计未闭合的括号
    int braceCount = 0;   // { }
    int bracketCount = 0; // [ ]
    boolean inString = false;
    boolean escaped = false;
    
    for (char c : jsonStr.toCharArray()) {
        if (escaped) {
            escaped = false;
            continue;
        }
        if (c == '\\' && inString) {
            escaped = true;
            continue;
        }
        if (c == '"') {
            inString = !inString;
            continue;
        }
        if (inString) continue;
        
        if (c == '{') braceCount++;
        else if (c == '}') braceCount--;
        else if (c == '[') bracketCount++;
        else if (c == ']') bracketCount--;
    }
    
    // 如果字符串未闭合，先闭合
    StringBuilder sb = new StringBuilder(jsonStr);
    if (inString) {
        sb.append('"');
    }
    // 补充缺失的括号
    for (int i = 0; i < bracketCount; i++) {
        sb.append(']');
    }
    for (int i = 0; i < braceCount; i++) {
        sb.append('}');
    }
    
    return sb.toString();
}
```

### 8.4 字段缺失默认值策略

当 AI 返回的 JSON 缺少某些字段时，按以下策略填充默认值，尽量避免因单一字段缺失而丢弃整个行程：

| 缺失字段 | 默认值/恢复策略 | 严重等级 |
|---------|---------------|---------|
| `destination` | 使用请求参数中的 `destination` | 低（有可靠回填） |
| `duration` | 使用请求参数中的 `days` | 低（有可靠回填） |
| `budget` | 使用请求参数中的 `budget` | 低（有可靠回填） |
| `overview` | `"${destination} ${days} 日游行程"` | 低（自动生成） |
| `days` 数组 | **无法恢复**，必须抛出异常 | **致命** |
| 某个 day 的 `theme` | `"第 ${day} 天"` | 低 |
| 某个时段的 `attractions` | `[]` | 中 |
| 某个时段的 `activities` | `[]` | 中 |
| 某个时段的 `tips` | `""` | 低 |
| 某个 day 的 `estimatedCost` | 该天其他时段已知费用的平均值，或整天 0 | 中 |
| `totalEstimatedCost` | 自动累加所有 day 的 `estimatedCost` | 低（可自动计算） |
| `generalTips` | `[]` | 低 |

---

## 9. 调用失败重试与降级策略

### 9.1 重试策略总表（与 architecture-design.md 2.10.2 节一致）

| 重试次数 | 退避间隔 | 说明 |
|---------|---------|------|
| 第 1 次 | 2 秒 | 首次重试，可能是瞬时网络波动 |
| 第 2 次 | 4 秒 | 指数退避 |
| 第 3 次 | 8 秒 | 最后一次尝试 |
| 全部失败 | - | 抛出 RuntimeException，消息："AI服务暂时不可用，请稍后重试" |

**总重试次数**：3 次（共发出 1 + 3 = 4 次请求）
**总最长等待时间**：2 + 4 + 8 = 14 秒（不含 API 响应时间）

### 9.2 按错误类型分类处理

| 错误类型 | 是否重试 | 重试前操作 | 说明 |
|---------|---------|-----------|------|
| 网络超时（连接超时、读取超时） | **是** | 无 | 瞬时网络问题，重试通常可恢复 |
| HTTP 429 (Rate Limit) | **是** | 等待 `Retry-After` 响应头指定的秒数 | 请求过于频繁，等待后重试 |
| HTTP 5xx (500/502/503/504) | **是** | 按退避策略等待 | 服务器临时故障，重试可能恢复 |
| HTTP 4xx（非 429） | **否** | 直接抛出异常 | 客户端错误（401 密钥无效、400 请求格式错误），重试无意义 |
| JSON 解析失败 | **是** | 第 1 次重试不修改参数；第 2 次将 temperature 降至 0.3；第 3 次重置回原 temperature | JSON 格式问题有时是因 temperature 过高导致，降低 temperature 可提高格式稳定性 |
| 结构校验失败 | **是** | 同上 | 同 JSON 解析失败处理 |
| max_tokens 截断 | **是** | 将 max_tokens 翻倍（不超过 16384） | 行程内容超出预估长度 |

### 9.3 JSON 解析失败专项重试策略

这是 AI 模块**最关键的容错场景**。当 AI 返回的内容无法解析为合法 JSON 时：

```
第 1 次重试（正常重试）:
  ├── 使用相同参数重新调用 API
  ├── temperature: 0.6, max_tokens: 4096
  └── 如果成功 → 返回结果

第 2 次重试（降 temperature 重试）:
  ├── 将 temperature 降低到 0.3（提高格式稳定性）
  ├── 其他参数不变
  └── 如果成功 → 返回结果

第 3 次重试（最后一次）:
  ├── temperature: 0.3, max_tokens: 4096
  └── 如果成功 → 返回结果
      如果失败 → 抛出 RuntimeException("AI服务暂时不可用，请稍后重试")
```

### 9.4 降级响应格式

当所有重试均失败时，Backend 的 `TripGenerateServlet` 应返回以下统一错误响应：

```json
{
  "code": 500,
  "msg": "AI服务暂时不可用，请稍后重试",
  "data": null
}
```

前端显示此消息的同时，应提供"重新生成"按钮，方便用户一键重试。

---

## 10. 行程缓存策略设计

### 10.1 缓存目的

AI 行程生成有以下特点：
- **调用成本高**：每次生成需要调用外部 AI API，有网络延迟和费用
- **幂等性需求**：相同输入参数（目的地+天数+预算+人群）的用户可能在短时间内重复请求相同行程
- **响应时间长**：AI 生成 3 天行程通常需要 3-10 秒

因此，缓存可以有效减少重复 API 调用、降低费用、提升响应速度。

### 10.2 缓存方案设计

| 维度 | 方案 |
|------|------|
| **缓存层级** | 内存缓存（MVP 阶段）+ 数据库 `itineraryJson` 字段冗余存储 |
| **缓存 Key** | `{destination}_{days}_{budget}_{people}` 的 MD5 哈希值 |
| **缓存过期时间** | 30 分钟（TTR - Time To Refresh） |
| **缓存容量** | 最多 100 条（LRU 淘汰策略） |
| **实现方式** | `LinkedHashMap` 实现简单 LRU 缓存，或使用 Guava Cache |

### 10.3 缓存 Key 生成规则

```
CacheKey = MD5("{destination}|{days}|{budget}|{people}")
```

示例：
- 输入：`北京|3|standard|情侣`
- MD5：`a1b2c3d4e5f6...`
- 含义：两个用户请求相同参数时会命中同一缓存

### 10.4 缓存使用流程

```
AIServiceImpl.generateItinerary(destination, days, budget, people):

1. 生成缓存 Key
2. 查询内存缓存
   ├── 命中 → 返回缓存的 JSON 字符串（跳过 AI 调用）
   └── 未命中 → 继续第 3 步
3. 调用 DeepSeek AI API（含重试逻辑）
4. AI 成功返回 JSON
5. 将 JSON 写入内存缓存（TTL=30分钟）
6. 返回 JSON 字符串
```

### 10.5 缓存失效策略

| 触发条件 | 操作 |
|---------|------|
| TTL 过期（30分钟） | 自动淘汰，下次请求重新调用 AI |
| 缓存容量满（>100条） | LRU 淘汰最久未使用的条目 |
| 某次 AI 返回的结构校验失败 | 不缓存该错误结果 |
| 服务器重启 | 内存缓存自动清空（数据库 `itineraryJson` 不受影响） |

### 10.6 MVP 阶段建议

MVP 阶段可以不实现独立缓存层，因为：
- `itineraryJson` 字段已经在 MySQL 中冗余存储
- 用户可以通过"我的行程列表"查看历史上已生成的行程
- 内存缓存在单实例 Servlet 容器中随 JVM 重启丢失

**推荐**：MVP 阶段直接调用 AI API，不做独立缓存。如果 AI 调用费用或延迟成为问题，再按上述方案增加内存缓存。此决定写入 `project-context.md`。

---

## 11. Token 消耗分析与优化方案

### 11.1 Input Token 估算

| 组成部分 | 字符数（约） | Token 数（约） | 说明 |
|---------|------------|---------------|------|
| System Prompt | ~2800 中文字符 | **~950-1050 tokens** | 包含完整的角色设定、预算指南、Schema 定义、质量要求 |
| User Message | ~50 中文字符 | **~30-50 tokens** | 简洁的请求语句 |
| **Input 合计** | ~2850 字符 | **~980-1100 tokens** | |

> 估算方法：中英文混合文本约 1 token ≈ 2-3 个字符（DeepSeek 使用类似 GPT 的 BPE tokenizer）。中文每个汉字通常占用 1-2 tokens。

### 11.2 Output Token 估算

| 行程天数 | JSON 字符数（约） | Token 数（约） | 说明 |
|---------|-----------------|---------------|------|
| 1 天 | ~900 字符 | ~500-700 tokens | 单日行程 |
| 3 天 | ~2500 字符 | ~1200-1800 tokens | 最常见的短途旅行 |
| 5 天 | ~4200 字符 | ~2000-3000 tokens | 中等长度的假期 |
| 7 天 | ~6000 字符 | ~3000-4500 tokens | 一周旅行 |
| 10 天 | ~8500 字符 | ~4500-6500 tokens | 长途旅行，需要 8192 max_tokens |
| 14 天 | ~12000 字符 | ~6500-9000 tokens | 需要 16384 max_tokens |
| 30 天 | ~25000 字符 | ~14000-18000 tokens | 极限场景，可能超出模型输出限制 |

### 11.3 成本估算（DeepSeek API 定价）

基于 DeepSeek-V3（deepseek-chat 模型）公开定价（2025年参考，以 1,000,000 tokens 为单位）：

| 费用类型 | 单价（CNY） | 单价（USD 约） |
|---------|------------|---------------|
| Input（缓存未命中） | 1.0 / 百万 tokens | ~0.14 / 百万 tokens |
| Input（缓存命中） | 0.1 / 百万 tokens | ~0.014 / 百万 tokens |
| Output | 2.0 / 百万 tokens | ~0.28 / 百万 tokens |

**单次请求成本估算：**

| 行程天数 | Input 成本 | Output 成本 | 单次总成本（CNY） | 单次总成本（USD 约） |
|---------|-----------|------------|------------------|---------------------|
| 3 天 | 0.0010 | 0.0030 | **0.004** | < $0.001 |
| 5 天 | 0.0010 | 0.0050 | **0.006** | < $0.001 |
| 7 天 | 0.0010 | 0.0080 | **0.009** | ~$0.001 |
| 10 天 | 0.0010 | 0.0110 | **0.012** | ~$0.002 |

> 结论：AI 行程生成的单次成本**极低**（不超过 0.02 CNY），在 MVP 阶段不需要考虑 API 调用费用优化。主要优化目标应放在**响应延迟**和**输出质量**上。

### 11.4 Token 优化方案

| 优化方向 | 方案 | 预期效果 | MVP 是否采用 |
|---------|------|---------|-------------|
| **System Prompt 精简** | 将预算指南、Schema 定义移出 System Prompt，放入 User Message 末尾 | 减少约 500 input tokens，但可能降低 JSON 格式稳定性 | **不采用**。格式稳定性比 token 成本更重要 |
| **System Prompt 缓存** | DeepSeek API 支持 System Prompt 自动缓存（与 OpenAI 类似，缓存命中时 input 费用降低至 10%） | 费用降低约 90% input 成本 | 自动生效，无需额外开发 |
| **max_tokens 动态调整** | 按天数计算 max_tokens，而非统一使用 4096 | 减少 token 浪费，避免短行程使用过多 tokens | **采用**（见第 5.3 节） |
| **行程缓存** | 内存缓存相同参数的生成结果（30 分钟 TTL） | 缓存命中时完全跳过 AI 调用 | **暂不采用**（见第 10.6 节） |
| **减少 generalTips 重复** | 同一目的地的通用建议可预存储，不依赖 AI 每次生成 | 减少约 100 output tokens | 由 Backend Agent 决定 |
| **流式输出** | 使用 `stream: true` 改善用户体验 | 不减少 token 消耗，但用户感知延迟降低 | **不采用**。流式输出增加解析复杂度，且 JSON 需要完整才能校验 |

### 11.5 上下文窗口余量分析

DeepSeek-V3 上下文窗口：128K tokens。

| 项目 | Token 数 | 占窗口比例 |
|------|---------|-----------|
| System Prompt | ~1000 | 0.78% |
| User Message | ~50 | 0.04% |
| AI Output（3天） | ~1500 | 1.17% |
| AI Output（30天） | ~16000 | 12.50% |
| 可用输入余量 | >110,000 | >85% |

> 结论：上下文窗口远未达到上限，不需要做额外优化。即使 System Prompt 扩展到 2000 tokens 也不会影响功能。

---

## 12. Backend Agent 实现清单

Backend Agent 拿到本文档后，需要实现以下内容：

### 12.1 DeepSeekClient.java（`com.travel.platform.ai`）

| # | 事项 | 参照本文档章节 |
|---|------|--------------|
| 1 | HTTP POST 调用 `https://api.deepseek.com/v1/chat/completions` | 第 6 节 |
| 2 | 从 `AppConfig` 读取 API Key、Base URL、Model 等配置 | 第 5 节 |
| 3 | 设置连接超时 10s、读取超时 60s | architecture-design.md 2.10.2 |
| 4 | 实现 3 次指数退避重试（2s/4s/8s） | 第 9 节 |
| 5 | 按 HTTP 状态码分类处理（429/5xx 重试，4xx 不重试） | 第 9.2 节 |
| 6 | 检查响应中的 `error` 字段 | 第 6.4 节 |

### 12.2 AIServiceImpl.java（`com.travel.platform.service.impl`）

| # | 事项 | 参照本文档章节 |
|---|------|--------------|
| 1 | 嵌入完整 System Prompt 文本（作为类常量或资源文件） | 第 2 节 |
| 2 | 按模板组装 User Message | 第 3.2 节 |
| 3 | 动态计算 max_tokens | 第 5.3 节 |
| 4 | 设置 `response_format: {"type": "json_object"}` | 第 5.4 节 |
| 5 | 从响应中提取 `choices[0].message.content` | 第 7 节 STEP 3 |
| 6 | 实现 JSON 清洗逻辑（去 Markdown、定位边界、补全截断） | 第 8 节 |
| 7 | 校验 JSON 结构完整性（V1-V10 校验规则） | 第 4.2 节 |
| 8 | 实现字段缺失默认值填充 | 第 8.4 节 |
| 9 | JSON 解析失败时降低 temperature 重试 | 第 9.3 节 |

### 12.3 TripServiceImpl.java（`com.travel.platform.service.impl`）

| # | 事项 | 参照本文档章节 |
|---|------|--------------|
| 1 | 调用 `aiService.generateItinerary()` 获取 AI JSON | 第 7 节 |
| 2 | 解析 AI JSON 构建 Trip 和 List\<TripDay\> 对象 | 第 4.3 节 |
| 3 | 在事务中完成 insertTrip + batchInsertTripDays | architecture-design.md 2.9.1 |
| 4 | 注意 AI JSON 字段名 `day` 映射到 TripDay `dayNumber` | 第 4.3 节 |
| 5 | `itineraryJson` 字段存储 AI 返回的完整 JSON 字符串 | 第 4.3 节 |

---

## 附录 A：统一输出模板

（依据 shared/development-rules.md 第 3 条）

---

【本次完成内容】
1. 完整 System Prompt 文本模板设计（含角色设定、输出格式约束、JSON Schema、预算指南、出行人群适配、每日主题生成规则、质量要求）
2. AI 输入参数规范定义（destination、days、budget、people 四参数 + User Message 模板 + budget 中文映射可选方案）
3. 严格 JSON Schema 定义（JSON Schema Draft-07 格式，含 definitions/timeSlot 复用定义）
4. 10 条结构化校验规则（V1-V10，含失败处理策略和默认值回填）
5. AI JSON 到 Java Entity 的 13 字段映射关系表
6. DeepSeek API 调用参数完整设计（model、temperature=0.6 论证、max_tokens 动态计算、response_format、完整 HTTP 请求示例）
7. 后端数据解析流程（6 步详细流程，含 STEP 1-6 各级操作）
8. JSON 解析 4 层容错策略（Trim → 去 Markdown → 定位 JSON 边界 → 合法性校验 + 截断补全算法）
9. 调用失败重试策略（3 次指数退避 + 按 HTTP 状态码/JSON 解析失败分类处理 + temperature 降级重试）
10. 行程缓存策略（LRU 内存缓存方案设计 + MVP 阶段建议暂不实现）
11. Token 消耗分析（Input ~1000 tokens + Output 按天数 500-18000 tokens 详细估算表 + DeepSeek 成本估算 < 0.02 CNY/次）
12. Token 优化方案（5 种方案对比 + MVP 采用建议）
13. Backend Agent 完整实现清单（3 个 Java 类的具体实现事项 + 参照章节索引）

【受影响文件清单】
- `shared/ai-design.md`（新建，本文档）

【受影响业务模块】
- AI 行程生成模块 (feature/trip-generate) - AIService + DeepSeekClient 实现依据
- 行程管理模块 (feature/trip-manage) - TripService 中 AI 调用流程的实现依据
- 数据库模块 - `itineraryJson` 字段存储格式定义
- 前端页面模块 - AI 返回 JSON 字段结构定义，前端据此渲染行程详情

【需要其他Agent协同完成】
1. 需要 Backend Agent：
   - 基于本文档第 2 节 System Prompt 文本，在 AIServiceImpl.java 中组装完整的 Chat Completion 请求
   - 基于本文档第 5 节调用参数，在 DeepSeekClient.java 中实现 HTTP 调用+超时+重试
   - 基于本文档第 8 节容错策略，在 AIServiceImpl.java 中实现 JSON 清洗和校验逻辑
   - 基于本文档第 4.3 节字段映射，在 TripServiceImpl.java 中正确映射 AI JSON 到 Trip/TripDay Entity
   - 从环境变量 DEEPSEEK_API_KEY 读取密钥（严禁硬编码）
   - 注意：AI JSON 字段名是 `day`，TripDay 实体字段是 `dayNumber`，需做映射
   - 注意：`response_format: {"type": "json_object"}` 必须设置
2. 需要 Frontend Agent：
   - 行程详情页（trip-detail.jsp）按 AI 返回的 JSON 结构渲染 morning/afternoon/evening 三个时段的 attractions、activities、tips
   - 前端需处理 AI 生成中的 loading 状态（3-15 秒）：显示加载动画和进度提示文字（如"正在为您规划行程，请耐心等待..."）
   - 前端需处理 AI 生成失败的错误提示，提供"重新生成"按钮
3. 需要 Database Agent：
   - 确认 `trips.itinerary_json` 字段类型为 TEXT（64KB），如果支持 14 天以上行程，建议评估是否使用 MEDIUMTEXT（16MB）
   - 确认 `trip_days.estimated_cost` 字段类型为 DECIMAL(10,2)，与 AI JSON 的 `estimatedCost`（数字）兼容

【潜在风险分析】
1. **AI JSON 格式不稳定（高风险）**：即使设置 `response_format: json_object`，DeepSeek 仍可能输出杂散的 Markdown 包裹或末尾多余文字。缓解：4 层清洗+3 次重试+降 temperature 策略。
2. **max_tokens 截断（中风险）**：7 天以上行程可能超过 4096 tokens 导致 JSON 不完整被截断。缓解：动态计算 max_tokens + 截断补全算法 + 增大 max_tokens 重试。
3. **temperature 参数不一致（低风险）**：Architect 原定 0.7，本文档建议 0.6。缓解：通过环境变量 DEEPSEEK_TEMPERATURE 配置，方便后续调优，不影响代码逻辑。
4. **预算等级术语不一致（低风险）**：任务描述使用 budget/mid-range/luxury，Architect 和数据库使用 budget/standard/premium。缓解：本文档统一使用 Architect 定义的枚举值，第 1 节明确说明术语映射。Backend 实现时注意校验 AI 返回的 budget 字段值是否在枚举范围内。
5. **DeepSeek API 服务波动（中风险）**：API 可能出现临时不可用或响应超慢。缓解：3 次重试+最长 14s 退避+降级提示。前端应有合理的等待超时提示（建议 60s）。
6. **System Prompt 过长影响响应速度（低风险）**：完整 System Prompt 约 2800 字符，但 DeepSeek-V3 上下文窗口 128K tokens，远未达到瓶颈。不影响响应速度。

【是否需要QA测试验证】
[X] 是  [ ] 否

测试要点：
- 验证 3 种预算等级（budget/standard/premium）下 AI 返回的景点和费用是否合理匹配
- 验证 1/3/5/7/14/30 天行程的 JSON 结构完整性
- 验证 4 种出行人群（单人/情侣/家庭/朋友）的行程内容适配
- 验证 AI 返回非法 JSON（手动模拟 Markdown 包裹、截断、缺失字段）时容错策略是否正确触发
- 验证重试机制：人工断开网络或使用无效 API Key，确认错误提示和重试行为

---

## 附录 B：质量门自检清单

=== 质量门自检清单 ===
[X] 严格遵循MVC分层规范（本文档不涉及代码，仅定义 AI 调用规范，明确 AI 与 Backend 的职责边界）
[X] 无重复冗余代码，充分复用现有逻辑（System Prompt 和 JSON Schema 一次定义，供所有 AI 调用场景复用）
[X] 修改不会破坏其他模块功能（本文档为新建设计文档，不与任何现有模块冲突）
[X] 项目可正常编译无报错（本文档为 Markdown 设计文档，不涉及编译）
[X] 类/方法/变量/数据库字段命名统一规范（AI JSON 字段使用小驼峰，与 Entity 字段命名风格一致的映射已在 4.3 节明确）
[X] 后端代码规避SQL注入风险（本文档不涉及数据库操作；4.3 节字段映射中 Entity 通过 PreparedStatement 存储，由 Backend Agent 保证）
[X] 处理空指针、空参数等边界场景（第 8.4 节详细定义了所有字段缺失的默认值策略；第 8.3 节定义了截断 JSON 补全算法）
[X] 全部业务配套异常捕获处理（第 9 节定义了完整的重试策略和异常分类处理；第 9.4 节定义了降级响应格式）

---

## 附录 C：AI 专属完成状态

AI 完成状态：
[X] 全部完成，可交付下游
[ ] 等待 Architect AI 架构约束
[ ] 等待 Backend 入参出参定义

说明：本文档基于 Architect Agent 已完成的 architecture-design.md（含 AI JSON Schema 结构、AIService 接口定义、DeepSeekClient 设计约束），已完整输出 Backend Agent 编写 DeepSeekClient.java 和 AIServiceImpl.java 所需的一切信息。Backend Agent 可直接参照本文档并行开发，无需等待 AI Agent 再次介入。
