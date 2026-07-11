package com.travel.platform.controller;

import com.travel.platform.entity.Trip;
import com.travel.platform.entity.TripDay;
import com.travel.platform.service.TripService;
import com.travel.platform.service.impl.TripServiceImpl;
import com.travel.platform.util.JsonUtil;
import java.io.BufferedReader;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * Servlet for single trip detail operations.
 * GET    /api/trips/detail?id=42  - get trip detail with trip days
 * PUT    /api/trips/detail?id=42  - update trip
 * DELETE /api/trips/detail?id=42  - delete trip
 */
public class TripDetailServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private final TripService tripService = new TripServiceImpl();

    private static final String ERR_INTERNAL = "服务器内部错误，请稍后重试";

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json; charset=UTF-8");
        resp.setCharacterEncoding("UTF-8");

        try {
            int tripId = getRequiredId(req, resp);
            if (tripId < 0) {
                resp.setStatus(400);
                return; // Error already written
            }

            Trip trip = tripService.getTripDetail(tripId);
            if (trip == null) {
                resp.setStatus(404);
                resp.getWriter().write(JsonUtil.errorResponse(404, "行程不存在"));
                return;
            }

            List<TripDay> tripDays = tripService.getTripDays(tripId);

            // Build response
            Map<String, Object> tripMap = buildTripMap(trip);
            List<Map<String, Object>> dayList = buildTripDayList(tripDays);

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("trip", tripMap);
            data.put("tripDays", dayList);

            resp.getWriter().write(JsonUtil.successResponse("success", data));

        } catch (Exception e) {
            System.err.println("[TripDetailServlet] GET error: " + e.getMessage());
            e.printStackTrace();
            resp.setStatus(500);
            resp.getWriter().write(JsonUtil.errorResponse(500, ERR_INTERNAL));
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json; charset=UTF-8");
        resp.setCharacterEncoding("UTF-8");

        try {
            int tripId = getRequiredId(req, resp);
            if (tripId < 0) {
                resp.setStatus(400);
                return;
            }

            // Read request body
            StringBuilder body = new StringBuilder();
            try (BufferedReader reader = req.getReader()) {
                String line;
                while ((line = reader.readLine()) != null) {
                    body.append(line);
                }
            }

            if (body.length() == 0) {
                resp.setStatus(400);
                resp.getWriter().write(JsonUtil.errorResponse(400, "请求体不能为空"));
                return;
            }

            // Parse parameters
            Map<String, Object> params = JsonUtil.parseObject(body.toString());

            // Load existing trip to preserve fields not in request (Bug #2 fix)
            Trip existing = tripService.getTripDetail(tripId);
            if (existing == null) {
                resp.setStatus(404);
                resp.getWriter().write(JsonUtil.errorResponse(404, "行程不存在"));
                return;
            }

            // Build updated trip: only override fields present in request
            String destName = params.containsKey("destinationName")
                    ? getString(params, "destinationName", null)
                    : existing.getDestinationName();
            int durDays = params.containsKey("durationDays")
                    ? getInt(params, "durationDays", -1)
                    : existing.getDurationDays();
            String budget = params.containsKey("budgetLevel")
                    ? getString(params, "budgetLevel", null)
                    : existing.getBudgetLevel();
            String people = params.containsKey("peopleInfo")
                    ? getString(params, "peopleInfo", null)
                    : existing.getPeopleInfo();
            // Bug #2 fix: only update itineraryJson if explicitly provided
            String itinerary = params.containsKey("itineraryJson")
                    ? getString(params, "itineraryJson", null)
                    : existing.getItineraryJson();

            // Bug #6 fix: parameter validation
            if (destName == null || destName.trim().isEmpty()) {
                resp.setStatus(400);
                resp.getWriter().write(
                        JsonUtil.errorResponse(400, "目的地名称不能为空"));
                return;
            }
            if (destName.trim().length() > 100) {
                resp.setStatus(400);
                resp.getWriter().write(
                        JsonUtil.errorResponse(400, "目的地名称过长（最多100字符）"));
                return;
            }
            if (durDays < 1 || durDays > 30) {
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
            String budgetLower = budget.trim().toLowerCase();
            if (!"budget".equals(budgetLower) && !"standard".equals(budgetLower)
                    && !"premium".equals(budgetLower)) {
                resp.setStatus(400);
                resp.getWriter().write(JsonUtil.errorResponse(400,
                        "预算等级无效，必须是 budget / standard / premium"));
                return;
            }
            if (people != null && people.trim().length() > 50) {
                resp.setStatus(400);
                resp.getWriter().write(
                        JsonUtil.errorResponse(400, "出行人群描述过长（最多50字符）"));
                return;
            }

            Trip trip = new Trip();
            trip.setId(tripId);
            trip.setDestinationName(destName.trim());
            trip.setDurationDays(durDays);
            trip.setBudgetLevel(budgetLower);
            trip.setPeopleInfo(people != null ? people.trim() : "单人");
            trip.setItineraryJson(itinerary);

            // Parse tripDays from request
            List<TripDay> newTripDays = params.containsKey("tripDays")
                    ? parseTripDays(params, tripId)
                    : tripService.getTripDays(tripId);

            Trip updated = tripService.updateTrip(trip, newTripDays);

            Map<String, Object> data = buildTripMap(updated);
            resp.getWriter().write(JsonUtil.successResponse("行程更新成功", data));

        } catch (IllegalArgumentException e) {
            resp.setStatus(400);
            resp.getWriter().write(JsonUtil.errorResponse(400, e.getMessage()));
        } catch (RuntimeException e) {
            System.err.println("[TripDetailServlet] PUT error: " + e.getMessage());
            e.printStackTrace();
            // Bug #10 fix: return generic message, log details
            resp.setStatus(500);
            resp.getWriter().write(JsonUtil.errorResponse(500, ERR_INTERNAL));
        } catch (Exception e) {
            System.err.println("[TripDetailServlet] PUT error: " + e.getMessage());
            e.printStackTrace();
            resp.setStatus(500);
            resp.getWriter().write(JsonUtil.errorResponse(500, ERR_INTERNAL));
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json; charset=UTF-8");
        resp.setCharacterEncoding("UTF-8");

        try {
            int tripId = getRequiredId(req, resp);
            if (tripId < 0) {
                resp.setStatus(400);
                return;
            }

            tripService.deleteTrip(tripId);
            resp.getWriter().write(JsonUtil.successResponse("行程删除成功", null));

        } catch (RuntimeException e) {
            System.err.println("[TripDetailServlet] DELETE error: " + e.getMessage());
            e.printStackTrace();
            if (e.getMessage() != null && e.getMessage().contains("不存在")) {
                resp.setStatus(404);
                resp.getWriter().write(JsonUtil.errorResponse(404, "行程不存在"));
            } else {
                resp.setStatus(500);
                resp.getWriter().write(JsonUtil.errorResponse(500, ERR_INTERNAL));
            }
        } catch (Exception e) {
            System.err.println("[TripDetailServlet] DELETE error: " + e.getMessage());
            e.printStackTrace();
            resp.setStatus(500);
            resp.getWriter().write(JsonUtil.errorResponse(500, ERR_INTERNAL));
        }
    }

    // ==================== Helpers ====================

    private int getRequiredId(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        String idParam = req.getParameter("id");
        if (idParam == null || idParam.trim().isEmpty()) {
            resp.getWriter().write(JsonUtil.errorResponse(400, "缺少参数：id"));
            return -1;
        }
        try {
            return Integer.parseInt(idParam.trim());
        } catch (NumberFormatException e) {
            resp.getWriter().write(JsonUtil.errorResponse(400, "参数id格式错误"));
            return -1;
        }
    }

    private String getString(Map<String, Object> map, String key, String defaultValue) {
        Object value = map.get(key);
        if (value != null && !value.toString().isEmpty()) {
            return value.toString();
        }
        return defaultValue;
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

    @SuppressWarnings("unchecked")
    private List<TripDay> parseTripDays(Map<String, Object> params, int tripId) {
        List<TripDay> days = new ArrayList<>();
        Object daysObj = params.get("tripDays");
        if (!(daysObj instanceof List)) {
            throw new IllegalArgumentException("tripDays必须是数组");
        }
        List<Object> daysList = (List<Object>) daysObj;
        for (Object obj : daysList) {
            if (!(obj instanceof Map)) {
                throw new IllegalArgumentException("每日行程必须是JSON对象");
            }
            Map<String, Object> dayMap = (Map<String, Object>) obj;
            TripDay day = new TripDay();
            day.setTripId(tripId);
            day.setDayNumber(getInt(dayMap, "dayNumber", 1));
            day.setTheme(getString(dayMap, "theme", ""));
            day.setMorningJson(getString(dayMap, "morningJson", "{}"));
            day.setAfternoonJson(getString(dayMap, "afternoonJson", "{}"));
            day.setEveningJson(getString(dayMap, "eveningJson", "{}"));
            Object cost = dayMap.get("estimatedCost");
            if (cost instanceof Number) {
                day.setEstimatedCost(BigDecimal.valueOf(((Number) cost).doubleValue()));
            } else if (cost instanceof String) {
                try {
                    day.setEstimatedCost(new BigDecimal((String) cost));
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("预估费用格式错误", e);
                }
            } else {
                day.setEstimatedCost(BigDecimal.ZERO);
            }
            days.add(day);
        }
        return days;
    }

    private Map<String, Object> buildTripMap(Trip trip) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", trip.getId());
        map.put("destinationName", trip.getDestinationName());
        map.put("durationDays", trip.getDurationDays());
        map.put("budgetLevel", trip.getBudgetLevel());
        map.put("peopleInfo", trip.getPeopleInfo());
        map.put("itineraryJson", trip.getItineraryJson());
        if (trip.getCreatedAt() != null) {
            map.put("createdAt", trip.getCreatedAt().toString());
        }
        if (trip.getUpdatedAt() != null) {
            map.put("updatedAt", trip.getUpdatedAt().toString());
        }
        return map;
    }

    private List<Map<String, Object>> buildTripDayList(List<TripDay> tripDays) {
        List<Map<String, Object>> list = new ArrayList<>();
        if (tripDays == null) {
            return list;
        }
        for (TripDay day : tripDays) {
            Map<String, Object> dayMap = new LinkedHashMap<>();
            dayMap.put("id", day.getId());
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
