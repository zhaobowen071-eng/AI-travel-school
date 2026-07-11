package com.travel.platform.controller;

import com.travel.platform.entity.Trip;
import com.travel.platform.entity.TripDay;
import com.travel.platform.service.TripService;
import com.travel.platform.service.impl.TripServiceImpl;
import com.travel.platform.util.JsonUtil;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * Servlet for AI trip generation.
 * POST /api/trips/generate
 *
 * <p>Request Body: {"destination": "...", "days": 3, "budget": "standard", "people": "..."}</p>
 */
public class TripGenerateServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private final TripService tripService = new TripServiceImpl();

    private static final String ERR_INTERNAL = "服务器内部错误，请稍后重试";

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json; charset=UTF-8");
        resp.setCharacterEncoding("UTF-8");

        try {
            // 1. Read request body
            StringBuilder body = new StringBuilder();
            try (BufferedReader reader = req.getReader()) {
                String line;
                while ((line = reader.readLine()) != null) {
                    body.append(line);
                }
            }

            if (body.length() == 0) {
                resp.setStatus(400);
                resp.getWriter().write(
                        JsonUtil.errorResponse(400, "请求体不能为空"));
                return;
            }

            // 2. Parse parameters
            Map<String, Object> params = JsonUtil.parseObject(body.toString());
            String destination = getString(params, "destination");
            int days = getInt(params, "days", 1);
            String budget = getString(params, "budget");
            String people = getString(params, "people");
            if (people == null || people.isEmpty()) {
                people = "单人";
            }

            // 3. Validate
            if (destination == null || destination.trim().isEmpty()) {
                resp.setStatus(400);
                resp.getWriter().write(
                        JsonUtil.errorResponse(400, "目的地不能为空"));
                return;
            }
            if (days < 1 || days > 30) {
                resp.setStatus(400);
                resp.getWriter().write(
                        JsonUtil.errorResponse(400, "出行天数必须在1-30之间"));
                return;
            }
            if (budget == null || budget.trim().isEmpty()) {
                resp.setStatus(400);
                resp.getWriter().write(
                        JsonUtil.errorResponse(400, "预算等级不能为空"));
                return;
            }

            // 4. Generate trip
            Trip trip = tripService.generateTrip(
                    destination.trim(), days, budget.trim().toLowerCase(), people);

            // 5. Get trip days
            List<TripDay> tripDays = tripService.getTripDays(trip.getId());

            // 6. Build response data
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("tripId", trip.getId());
            data.put("destination", trip.getDestinationName());
            data.put("durationDays", trip.getDurationDays());
            data.put("budgetLevel", trip.getBudgetLevel());
            data.put("peopleInfo", trip.getPeopleInfo());
            data.put("itineraryJson", trip.getItineraryJson());
            data.put("tripDays", buildTripDayList(tripDays));
            if (trip.getCreatedAt() != null) {
                data.put("createdAt", trip.getCreatedAt().toString());
            }

            resp.getWriter().write(JsonUtil.successResponse("行程生成成功", data));

        } catch (IllegalArgumentException e) {
            resp.setStatus(400);
            resp.getWriter().write(JsonUtil.errorResponse(400, e.getMessage()));
        } catch (RuntimeException e) {
            System.err.println("[TripGenerateServlet] Error: " + e.getMessage());
            e.printStackTrace();
            resp.setStatus(500);
            resp.getWriter().write(JsonUtil.errorResponse(500, ERR_INTERNAL));
        } catch (Exception e) {
            System.err.println("[TripGenerateServlet] Unexpected error: " + e.getMessage());
            e.printStackTrace();
            resp.setStatus(500);
            resp.getWriter().write(JsonUtil.errorResponse(500, ERR_INTERNAL));
        }
    }

    // ==================== Helpers ====================

    private String getString(Map<String, Object> map, String key) {
        Object value = map.get(key);
        return value != null ? value.toString() : null;
    }

    private int getInt(Map<String, Object> map, String key, int defaultValue) {
        Object value = map.get(key);
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        if (value instanceof String) {
            try {
                return Integer.parseInt((String) value);
            } catch (NumberFormatException e) {
                return defaultValue;
            }
        }
        return defaultValue;
    }

    private List<Map<String, Object>> buildTripDayList(List<TripDay> tripDays) {
        List<Map<String, Object>> list = new java.util.ArrayList<>();
        if (tripDays == null) {
            return list;
        }
        for (TripDay day : tripDays) {
            Map<String, Object> dayMap = new LinkedHashMap<>();
            dayMap.put("dayNumber", day.getDayNumber());
            dayMap.put("theme", day.getTheme());
            dayMap.put("morningJson", day.getMorningJson());
            dayMap.put("afternoonJson", day.getAfternoonJson());
            dayMap.put("eveningJson", day.getEveningJson());
            dayMap.put("estimatedCost", day.getEstimatedCost());
            list.add(dayMap);
        }
        return list;
    }
}
