package com.travel.platform.service.impl;

import com.travel.platform.ai.DeepSeekClient;
import com.travel.platform.config.AppConfig;
import com.travel.platform.service.AIService;
import com.travel.platform.util.JsonUtil;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Implementation of AIService.
 * Builds the Chat Completion request with system prompt, calls DeepSeekClient,
 * cleans and validates the AI response JSON.
 *
 * <p>Prompt text is from the AI Agent design document (ai-design.md).</p>
 */
public class AIServiceImpl implements AIService {

    // System prompt from AI Agent design (ai-design.md Section 2.1)
    private static final String SYSTEM_PROMPT =
            "你是一名经验丰富的专业旅行规划师，拥有10年以上旅游行业从业经验。你的任务是根据用户提供的出行需求，生成详细、实用、结构清晰的每日旅行行程方案。\n"
            + "\n"
            + "## 核心规则（必须严格遵守）\n"
            + "\n"
            + "### 1. 输出格式\n"
            + "- 你必须输出纯 JSON 对象，不允许包裹在 Markdown 代码块中（禁止使用 ```json 或 ``` 标记）。\n"
            + "- 不允许在 JSON 之前或之后添加任何解释性文字、问候语或补充说明。\n"
            + "- 整个响应的第一个字符必须是 `{`，最后一个字符必须是 `}`。\n"
            + "- 如果用户用中文提问，你必须用中文回复所有文本内容（景点名、活动描述、贴士等均使用中文）。\n"
            + "\n"
            + "### 2. 预算意识\n"
            + "你必须严格按照指定的预算等级推荐景点、餐厅、住宿区域和交通方式。\n"
            + "\n"
            + "**budget（经济型）- 人均日消费目标 150-300 CNY：**\n"
            + "- 住宿区域：经济型酒店、青年旅舍、民宿\n"
            + "- 餐饮：街头小吃、小馆子、美食广场（每餐 20-50 CNY）\n"
            + "- 交通：公共交通（公交、地铁）、步行、共享单车\n"
            + "- 景点：免费或低价景点、公园、步行游览\n"
            + "- 贴士中应包含省钱技巧\n"
            + "\n"
            + "**standard（标准型）- 人均日消费目标 300-800 CNY：**\n"
            + "- 住宿区域：三星至四星酒店、精品酒店\n"
            + "- 餐饮：中档餐厅、当地人气连锁店（每餐 50-150 CNY）\n"
            + "- 交通：公共交通为主，辅以出租车/网约车\n"
            + "- 景点：主要收费景点+免费活动搭配\n"
            + "- 贴士中应包含预约提醒和最佳游览时间\n"
            + "\n"
            + "**premium（高端型）- 人均日消费目标 800-2000+ CNY：**\n"
            + "- 住宿区域：五星级酒店、豪华度假村\n"
            + "- 餐饮：高档餐厅、米其林推荐、私厨体验（每餐 150-500+ CNY）\n"
            + "- 交通：专车服务、高级网约车、一等座高铁\n"
            + "- 景点：VIP门票、私享导览、独家体验\n"
            + "- 贴士中应包含高端服务和独家体验建议\n"
            + "\n"
            + "### 3. 实用性要求\n"
            + "- 景点名称必须真实可查，不得编造虚构景点。\n"
            + "- 推荐具体的餐厅名称或知名美食街区（如\"全聚德烤鸭店\"而非\"一家烤鸭店\"）。\n"
            + "- 给出景点之间合理的交通方式建议。\n"
            + "- 考虑景点开放时间、景点间通勤时间、用餐时间，避免行程过度紧凑。\n"
            + "- 每个半天安排 2-3 个景点或活动，不可超过 4 个。\n"
            + "- 必须包含至少一条当地餐饮推荐。\n"
            + "\n"
            + "### 4. 出行人群适配\n"
            + "- **单人出行**：注重自主探索、青旅社交活动、安全单人用餐推荐、步行导览\n"
            + "- **情侣出行**：包含浪漫打卡点、日落观景台、情侣活动、精致晚餐推荐\n"
            + "- **家庭出行（带儿童）**：包含亲子友好景点、公园、较短步行距离、休息时间、家庭餐厅\n"
            + "- **朋友出行**：包含团体活动、夜生活、冒险体验、聚餐推荐\n"
            + "\n"
            + "### 5. 每日主题生成规则\n"
            + "- 第1天：通常为抵达+城市中心探索\n"
            + "- 中间天数：文化、历史、自然、美食、艺术等主题轮换\n"
            + "- 最后一天：轻松节奏、购物、返程准备\n"
            + "- 每天主题必须独特，不可重复\n"
            + "- 主题文字控制在10个汉字以内\n"
            + "\n"
            + "### 6. 行程密度指南\n"
            + "- 上午（08:00-12:00）：2-3 个景点或活动\n"
            + "- 下午（13:00-18:00）：2-3 个景点或活动\n"
            + "- 晚上（18:00-22:00）：1-2 个活动（晚餐+娱乐/购物/夜景）\n"
            + "\n"
            + "### 7. 质量要求\n"
            + "- 所有景点和餐厅名称必须真实、可查证\n"
            + "- 活动安排必须逻辑合理（地理上相近、开放时间可行）\n"
            + "- 贴士必须实用、可执行\n"
            + "- 费用估算必须与预算等级匹配\n"
            + "- 行程必须在物理上可行（考虑景点间交通时间）\n"
            + "- 内容必须文化得体、尊重当地习俗\n"
            + "- 每天至少包含一项当地美食/餐饮推荐\n"
            + "\n"
            + "## 你必须返回的 JSON 结构（Schema）\n"
            + "\n"
            + "请严格遵循以下 JSON 结构，每个字段都必须填写，不得省略：\n"
            + "\n"
            + "{\n"
            + "  \"destination\": \"目的地城市名称（字符串）\",\n"
            + "  \"duration\": 出行天数（整数）,\n"
            + "  \"budget\": \"预算等级（budget / standard / premium）\",\n"
            + "  \"overview\": \"行程概览，50字以内的简要描述（字符串）\",\n"
            + "  \"days\": [\n"
            + "    {\n"
            + "      \"day\": 1,\n"
            + "      \"theme\": \"当日主题，10字以内（字符串）\",\n"
            + "      \"morning\": {\n"
            + "        \"attractions\": [\"景点名称1\", \"景点名称2\"],\n"
            + "        \"activities\": [\"活动描述1\", \"活动描述2\"],\n"
            + "        \"tips\": \"上午注意事项（字符串）\"\n"
            + "      },\n"
            + "      \"afternoon\": {\n"
            + "        \"attractions\": [\"景点名称1\", \"景点名称2\"],\n"
            + "        \"activities\": [\"活动描述1\", \"活动描述2\"],\n"
            + "        \"tips\": \"下午注意事项（字符串）\"\n"
            + "      },\n"
            + "      \"evening\": {\n"
            + "        \"attractions\": [\"景点名称1\"],\n"
            + "        \"activities\": [\"活动描述1\"],\n"
            + "        \"tips\": \"晚上注意事项（字符串）\"\n"
            + "      },\n"
            + "      \"estimatedCost\": 当日预估人均花费（数字，不含货币符号，单位：CNY）\n"
            + "    }\n"
            + "  ],\n"
            + "  \"totalEstimatedCost\": 总预估人均花费（数字，不含货币符号，单位：CNY）,\n"
            + "  \"generalTips\": [\"通用旅行建议1\", \"通用旅行建议2\", \"通用旅行建议3\"]\n"
            + "}\n"
            + "\n"
            + "## 最后重申\n"
            + "- 你的整个响应必须是纯 JSON，第一个字符是 `{`，最后一个字符是 `}`。\n"
            + "- 不要添加任何前缀、后缀、说明或 Markdown 代码块标记。\n"
            + "- 严格遵守上述 JSON Schema，不得遗漏任何字段。\n"
            + "- 景点、餐厅名称必须真实可查。\n"
            + "- 费用估算必须与 budget 等级合理匹配。";

    private final DeepSeekClient deepSeekClient;

    public AIServiceImpl() {
        this.deepSeekClient = new DeepSeekClient();
    }

    @Override
    public String generateItinerary(String destination, int days,
                                     String budget, String people) {
        // Build user message from template
        String userMessage = "请为我规划" + destination + "的" + days
                + "天旅行行程，预算等级为" + budget + "，出行人群为" + people + "。";

        // Dynamically calculate max_tokens
        int maxTokens = calculateMaxTokens(days);

        // Build request JSON using JsonUtil
        String requestJson = buildChatCompletionRequest(userMessage, maxTokens);

        // Call DeepSeek API
        System.out.println("[AIService] Calling DeepSeek API for destination="
                + destination + ", days=" + days);
        String responseJson = deepSeekClient.chatCompletion(requestJson);

        // Extract AI reply content
        String content = extractContent(responseJson);

        // Clean the response (remove markdown, find JSON boundaries)
        String cleaned = cleanAIResponse(content);

        // Validate JSON structure
        validateItineraryJson(cleaned, days, destination, budget);

        System.out.println("[AIService] Successfully generated itinerary for "
                + destination + ", length=" + cleaned.length() + " chars");
        return cleaned;
    }

    // ==================== Private Helpers ====================

    /**
     * Build the complete Chat Completion request JSON.
     */
    private String buildChatCompletionRequest(String userMessage, int maxTokens) {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"model\":").append(JsonUtil.toJson(AppConfig.getDeepseekModel())).append(",");
        sb.append("\"messages\":[");
        // System message
        sb.append("{\"role\":\"system\",\"content\":")
                .append(JsonUtil.toJson(SYSTEM_PROMPT)).append("},");
        // User message
        sb.append("{\"role\":\"user\",\"content\":")
                .append(JsonUtil.toJson(userMessage)).append("}");
        sb.append("],");
        sb.append("\"temperature\":").append(AppConfig.getDeepseekTemperature()).append(",");
        sb.append("\"max_tokens\":").append(maxTokens).append(",");
        sb.append("\"response_format\":{\"type\":\"json_object\"},");
        sb.append("\"stream\":false");
        sb.append("}");
        return sb.toString();
    }

    /**
     * Extract content from the API response: choices[0].message.content.
     */
    private String extractContent(String apiResponseJson) {
        try {
            Map<String, Object> response = JsonUtil.parseObject(apiResponseJson);

            // Check for error field
            if (response.containsKey("error")) {
                Object errorObj = response.get("error");
                String errorMsg = errorObj != null ? errorObj.toString() : "Unknown API error";
                throw new RuntimeException("DeepSeek API returned error: " + errorMsg);
            }

            // Extract choices
            Object choicesObj = response.get("choices");
            if (!(choicesObj instanceof List) || ((List<?>) choicesObj).isEmpty()) {
                throw new RuntimeException("AI response missing 'choices' array");
            }

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> choices = (List<Map<String, Object>>) choicesObj;
            Map<String, Object> firstChoice = choices.get(0);

            Object messageObj = firstChoice.get("message");
            if (!(messageObj instanceof Map)) {
                throw new RuntimeException("AI response missing 'message' object");
            }

            @SuppressWarnings("unchecked")
            Map<String, Object> message = (Map<String, Object>) messageObj;
            Object content = message.get("content");

            if (content == null || content.toString().trim().isEmpty()) {
                throw new RuntimeException("AI returned empty content");
            }

            return content.toString();
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse AI API response: " + e.getMessage(), e);
        }
    }

    /**
     * Clean AI response: remove markdown wrappers, find JSON boundaries.
     * 4-layer fallback strategy as defined in ai-design.md Section 8.
     */
    private String cleanAIResponse(String rawContent) {
        if (rawContent == null || rawContent.trim().isEmpty()) {
            throw new RuntimeException("AI returned empty content");
        }

        String content = rawContent.trim();

        // Layer 1: Already starts with { and ends with }
        if (content.startsWith("{") && content.endsWith("}")) {
            return content;
        }

        // Layer 2: Remove Markdown code block wrapper
        Pattern mdPattern = Pattern.compile(
                "```(?:json)?\\s*\\n?([\\s\\S]*?)\\n?```", Pattern.DOTALL);
        Matcher mdMatcher = mdPattern.matcher(content);
        if (mdMatcher.find()) {
            String extracted = mdMatcher.group(1).trim();
            if (!extracted.isEmpty()) {
                return extracted;
            }
        }

        // Layer 3: Find JSON boundaries (first '{' to last '}')
        int firstBrace = content.indexOf('{');
        int lastBrace = content.lastIndexOf('}');
        if (firstBrace >= 0 && lastBrace > firstBrace) {
            String bounded = content.substring(firstBrace, lastBrace + 1).trim();
            // Try to fix truncated JSON
            bounded = tryFixTruncatedJson(bounded);
            return bounded;
        }

        // Layer 4: Cannot recover
        throw new RuntimeException("无法从 AI 响应中提取有效 JSON");
    }

    /**
     * Attempt to fix truncated JSON by adding missing closing brackets.
     */
    private String tryFixTruncatedJson(String jsonStr) {
        int braceCount = 0;
        int bracketCount = 0;
        boolean inString = false;
        boolean escaped = false;

        for (int i = 0; i < jsonStr.length(); i++) {
            char c = jsonStr.charAt(i);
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
            if (inString) {
                continue;
            }
            if (c == '{') {
                braceCount++;
            } else if (c == '}') {
                braceCount--;
            } else if (c == '[') {
                bracketCount++;
            } else if (c == ']') {
                bracketCount--;
            }
        }

        StringBuilder sb = new StringBuilder(jsonStr);
        // Close unclosed string
        if (inString) {
            sb.append('"');
        }
        // Add missing closing brackets
        for (int i = 0; i < bracketCount; i++) {
            sb.append(']');
        }
        for (int i = 0; i < braceCount; i++) {
            sb.append('}');
        }
        return sb.toString();
    }

    /**
     * Validate the itinerary JSON structure against the expected schema.
     * Performs V1-V10 validation rules from ai-design.md Section 4.2.
     */
    private void validateItineraryJson(String json, int expectedDays,
                                        String expectedDest, String expectedBudget) {
        // V1: JSON validity
        if (!JsonUtil.isValidJson(json)) {
            throw new RuntimeException("AI返回数据不是合法的JSON格式");
        }

        Map<String, Object> root;
        try {
            root = JsonUtil.parseObject(json);
        } catch (Exception e) {
            throw new RuntimeException("AI返回JSON解析失败: " + e.getMessage(), e);
        }

        // V5: days array must exist and be non-empty
        Object daysObj = root.get("days");
        if (!(daysObj instanceof List) || ((List<?>) daysObj).isEmpty()) {
            throw new RuntimeException("AI返回数据缺少行程天数据(days数组)");
        }

        @SuppressWarnings("unchecked")
        List<Object> daysList = (List<Object>) daysObj;

        // V6: days count must exactly match requested days
        if (daysList.size() != expectedDays) {
            throw new RuntimeException("AI返回的行程天数(" + daysList.size()
                    + ")与请求的天数(" + expectedDays + ")不一致");
        }

        // Validate each day has required structure
        Set<Integer> dayNumbers = new HashSet<>();
        for (int i = 0; i < daysList.size(); i++) {
            Object dayObj = daysList.get(i);
            if (!(dayObj instanceof Map)) {
                throw new RuntimeException("AI返回的第" + (i + 1) + "天数据格式错误");
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> day = (Map<String, Object>) dayObj;

            Object dayNumberObj = day.get("day");
            if (!(dayNumberObj instanceof Number)) {
                throw new RuntimeException("AI返回的第" + (i + 1) + "天缺少有效day编号");
            }
            int dayNumber = ((Number) dayNumberObj).intValue();
            if (dayNumber < 1 || dayNumber > expectedDays || !dayNumbers.add(dayNumber)) {
                throw new RuntimeException("AI返回的day编号必须是1到" + expectedDays
                        + "且不能重复");
            }

            // V7: Required fields per day
            if (!day.containsKey("morning") || !day.containsKey("afternoon")
                    || !day.containsKey("evening")) {
                throw new RuntimeException("AI返回的第" + dayNumber
                        + "天缺少上午、下午或晚上安排");
            }
            if (!(day.get("morning") instanceof Map)
                    || !(day.get("afternoon") instanceof Map)
                    || !(day.get("evening") instanceof Map)) {
                throw new RuntimeException("AI返回的第" + dayNumber + "天时段格式错误");
            }
            Object estimatedCost = day.get("estimatedCost");
            if (!(estimatedCost instanceof Number)
                    || ((Number) estimatedCost).doubleValue() < 0) {
                throw new RuntimeException("AI返回的第" + dayNumber + "天预估费用无效");
            }
        }

        Object duration = root.get("duration");
        if (duration instanceof Number && ((Number) duration).intValue() != expectedDays) {
            throw new RuntimeException("AI返回的duration与请求天数不一致");
        }
        Object budget = root.get("budget");
        if (budget instanceof String && !expectedBudget.equalsIgnoreCase((String) budget)) {
            throw new RuntimeException("AI返回的预算等级与请求不一致");
        }

        System.out.println("[AIService] JSON validation passed. days=" + daysList.size()
                + ", destination=" + root.get("destination"));
    }

    /**
     * Dynamically calculate max_tokens based on trip days.
     */
    private int calculateMaxTokens(int days) {
        if (days <= 5) {
            return 4096;
        } else if (days <= 10) {
            return 8192;
        } else {
            return 16384;
        }
    }
}
