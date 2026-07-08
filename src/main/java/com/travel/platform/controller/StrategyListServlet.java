package com.travel.platform.controller;

import com.travel.platform.entity.Strategy;
import com.travel.platform.service.StrategyService;
import com.travel.platform.service.impl.StrategyServiceImpl;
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
 * Servlet for strategy list.
 * GET /api/strategies?page=1&pageSize=10
 */
public class StrategyListServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private final StrategyService strategyService = new StrategyServiceImpl();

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

            List<Strategy> strategies = strategyService.listStrategies(page, pageSize);
            int total = strategyService.getStrategyCount();

            List<Map<String, Object>> list = new ArrayList<>();
            for (Strategy s : strategies) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", s.getId());
                item.put("destinationName", s.getDestinationName());
                item.put("country", s.getCountry());
                item.put("description", s.getDescription());
                item.put("imageUrl", s.getImageUrl());
                list.add(item);
            }

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("list", list);
            data.put("total", total);
            data.put("page", page);
            data.put("pageSize", pageSize);

            resp.getWriter().write(JsonUtil.successResponse("success", data));

        } catch (Exception e) {
            System.err.println("[StrategyListServlet] Error: " + e.getMessage());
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
