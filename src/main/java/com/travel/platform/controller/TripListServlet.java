package com.travel.platform.controller;

import com.travel.platform.entity.Trip;
import com.travel.platform.service.TripService;
import com.travel.platform.service.impl.TripServiceImpl;
import com.travel.platform.util.JsonUtil;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * Servlet for trip list.
 * GET /api/trips?page=1&pageSize=10
 */
public class TripListServlet extends HttpServlet {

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
            int page = getIntParam(req, "page", 1);
            int pageSize = getIntParam(req, "pageSize", 10);

            if (page < 1) {
                page = 1;
            }
            if (pageSize < 1 || pageSize > 100) {
                pageSize = 10;
            }

            List<Trip> trips = tripService.listTrips(page, pageSize);
            int total = tripService.getTripCount();

            // Build response
            List<Map<String, Object>> tripList = new ArrayList<>();
            for (Trip trip : trips) {
                Map<String, Object> tripMap = new LinkedHashMap<>();
                tripMap.put("id", trip.getId());
                tripMap.put("destinationName", trip.getDestinationName());
                tripMap.put("durationDays", trip.getDurationDays());
                tripMap.put("budgetLevel", trip.getBudgetLevel());
                tripMap.put("peopleInfo", trip.getPeopleInfo());
                if (trip.getCreatedAt() != null) {
                    tripMap.put("createdAt", trip.getCreatedAt().toString());
                }
                if (trip.getUpdatedAt() != null) {
                    tripMap.put("updatedAt", trip.getUpdatedAt().toString());
                }
                tripList.add(tripMap);
            }

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("list", tripList);
            data.put("total", total);
            data.put("page", page);
            data.put("pageSize", pageSize);

            resp.getWriter().write(JsonUtil.successResponse("success", data));

        } catch (Exception e) {
            System.err.println("[TripListServlet] Error: " + e.getMessage());
            e.printStackTrace();
            resp.setStatus(500);
            resp.getWriter().write(JsonUtil.errorResponse(500, ERR_INTERNAL));
        }
    }

    private int getIntParam(HttpServletRequest req, String name, int defaultValue) {
        String value = req.getParameter(name);
        if (value != null && !value.isEmpty()) {
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException e) {
                return defaultValue;
            }
        }
        return defaultValue;
    }
}
