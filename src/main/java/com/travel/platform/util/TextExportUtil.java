package com.travel.platform.util;

import com.travel.platform.entity.Trip;
import com.travel.platform.entity.TripDay;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Formats a trip and its trip days into a readable plain text for export/download.
 */
public final class TextExportUtil {

    private static final String SEPARATOR = "==========================================";
    private static final String SUB_SEPARATOR = "------------------------------------------";
    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private TextExportUtil() {
    }

    /**
     * Format a trip and its days into a human-readable plain text string.
     *
     * @param trip     the trip entity
     * @param tripDays the trip's day details
     * @return formatted text
     */
    public static String format(Trip trip, List<TripDay> tripDays) {
        StringBuilder sb = new StringBuilder();
        String destination = trip.getDestinationName() != null ? trip.getDestinationName() : "未知";

        // Header
        sb.append(SEPARATOR).append("\n");
        sb.append("  ").append(destination).append("旅行行程").append("\n");
        sb.append(SEPARATOR).append("\n");
        sb.append("目的地：").append(destination).append("\n");
        sb.append("天数：").append(trip.getDurationDays()).append("天").append("\n");
        sb.append("预算：").append(budgetToChinese(trip.getBudgetLevel())).append("\n");
        sb.append("出行人群：").append(
                trip.getPeopleInfo() != null ? trip.getPeopleInfo() : "单人").append("\n");
        if (trip.getCreatedAt() != null) {
            sb.append("生成时间：").append(trip.getCreatedAt().format(DATE_FMT)).append("\n");
        }
        sb.append("\n");

        // Days
        if (tripDays != null) {
            for (TripDay day : tripDays) {
                sb.append(SUB_SEPARATOR).append("\n");
                String theme = day.getTheme() != null ? day.getTheme() : "";
                sb.append("第").append(day.getDayNumber()).append("天");
                if (!theme.isEmpty()) {
                    sb.append("：").append(theme);
                }
                sb.append("\n");
                sb.append(SUB_SEPARATOR).append("\n");

                // Morning
                sb.append("【上午】\n");
                appendSlot(sb, day.getMorningJson());

                // Afternoon
                sb.append("【下午】\n");
                appendSlot(sb, day.getAfternoonJson());

                // Evening
                sb.append("【晚上】\n");
                appendSlot(sb, day.getEveningJson());

                if (day.getEstimatedCost() != null) {
                    sb.append("当日预估花费：").append(day.getEstimatedCost()).append("元\n");
                }
                sb.append("\n");
            }
        }

        // Try to extract total cost and tips from the raw itinerary JSON
        appendTotalAndTips(sb, trip.getItineraryJson());

        sb.append(SEPARATOR).append("\n");
        return sb.toString();
    }

    /**
     * Parse a single time slot JSON and append to text.
     * Expected format: {"attractions":[...], "activities":[...], "tips":"..."}
     */
    private static void appendSlot(StringBuilder sb, String slotJson) {
        if (slotJson == null || slotJson.isEmpty()) {
            sb.append("（暂无安排）\n");
            return;
        }

        try {
            java.util.Map<String, Object> slot = JsonUtil.parseObject(slotJson);

            // Attractions
            Object attractions = slot.get("attractions");
            if (attractions instanceof java.util.List && !((java.util.List<?>) attractions).isEmpty()) {
                sb.append("景点：");
                java.util.List<?> attrs = (java.util.List<?>) attractions;
                for (int i = 0; i < attrs.size(); i++) {
                    if (i > 0) {
                        sb.append(", ");
                    }
                    sb.append(attrs.get(i));
                }
                sb.append("\n");
            }

            // Activities
            Object activities = slot.get("activities");
            if (activities instanceof java.util.List && !((java.util.List<?>) activities).isEmpty()) {
                sb.append("活动：");
                java.util.List<?> acts = (java.util.List<?>) activities;
                for (int i = 0; i < acts.size(); i++) {
                    if (i > 0) {
                        sb.append("; ");
                    }
                    sb.append(acts.get(i));
                }
                sb.append("\n");
            }

            // Tips
            Object tips = slot.get("tips");
            if (tips instanceof String && !((String) tips).isEmpty()) {
                sb.append("贴士：").append(tips).append("\n");
            }

        } catch (Exception e) {
            sb.append(slotJson).append("\n");
        }
    }

    /**
     * Try to extract totalEstimatedCost and generalTips from the raw itinerary JSON.
     */
    @SuppressWarnings("unchecked")
    private static void appendTotalAndTips(StringBuilder sb, String itineraryJson) {
        if (itineraryJson == null || itineraryJson.isEmpty()) {
            return;
        }
        try {
            java.util.Map<String, Object> root = JsonUtil.parseObject(itineraryJson);

            // Total cost
            Object total = root.get("totalEstimatedCost");
            if (total instanceof Number) {
                sb.append("总预估花费：").append(total).append("元\n");
            }

            // General tips
            Object tips = root.get("generalTips");
            if (tips instanceof java.util.List && !((java.util.List<?>) tips).isEmpty()) {
                sb.append("旅行建议：\n");
                java.util.List<?> tipList = (java.util.List<?>) tips;
                for (int i = 0; i < tipList.size(); i++) {
                    sb.append(i + 1).append(". ").append(tipList.get(i)).append("\n");
                }
            }
        } catch (Exception e) {
            // Silently ignore - itineraryJson may not be parseable
        }
    }

    private static String budgetToChinese(String budget) {
        if (budget == null) {
            return "标准型";
        }
        switch (budget.toLowerCase()) {
            case "budget":
                return "经济型";
            case "standard":
                return "标准型";
            case "premium":
                return "高端型";
            default:
                return budget;
        }
    }
}
