package com.travel.platform.controller;

import com.travel.platform.entity.Strategy;
import com.travel.platform.service.StrategyService;
import com.travel.platform.service.impl.StrategyServiceImpl;
import com.travel.platform.util.JsonUtil;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * Servlet for strategy detail.
 * GET /api/strategies/detail?id=3
 */
public class StrategyDetailServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private final StrategyService strategyService = new StrategyServiceImpl();

    private static final String ERR_INTERNAL = "服务器内部错误，请稍后重试";

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json; charset=UTF-8");
        resp.setCharacterEncoding("UTF-8");

        String idParam = req.getParameter("id");
        if (idParam == null || idParam.trim().isEmpty()) {
            resp.setStatus(400);
            resp.getWriter().write(JsonUtil.errorResponse(400, "缺少参数：id"));
            return;
        }

        try {
            int strategyId = Integer.parseInt(idParam.trim());
            Strategy strategy = strategyService.getStrategyDetail(strategyId);

            if (strategy == null) {
                resp.setStatus(404);
                resp.getWriter().write(JsonUtil.errorResponse(404, "攻略不存在"));
                return;
            }

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("id", strategy.getId());
            data.put("destinationName", strategy.getDestinationName());
            data.put("country", strategy.getCountry());
            data.put("description", strategy.getDescription());
            data.put("overview", strategy.getOverview());
            data.put("topAttractions", strategy.getTopAttractions());
            data.put("culturalTips", strategy.getCulturalTips());
            data.put("practicalInfo", strategy.getPracticalInfo());
            data.put("imageUrl", strategy.getImageUrl());

            resp.getWriter().write(JsonUtil.successResponse("success", data));

        } catch (NumberFormatException e) {
            resp.setStatus(400);
            resp.getWriter().write(JsonUtil.errorResponse(400, "参数id格式错误"));
        } catch (Exception e) {
            System.err.println("[StrategyDetailServlet] Error: " + e.getMessage());
            e.printStackTrace();
            resp.setStatus(500);
            resp.getWriter().write(JsonUtil.errorResponse(500, ERR_INTERNAL));
        }
    }
}
