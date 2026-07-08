package com.travel.platform.controller;

import com.travel.platform.service.TripService;
import com.travel.platform.service.impl.TripServiceImpl;
import com.travel.platform.util.JsonUtil;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * Servlet for exporting a trip as plain text.
 * GET /api/trips/export?id=42
 *
 * <p>Returns text/plain (not JSON) for direct file download.</p>
 */
public class TripExportServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private final TripService tripService = new TripServiceImpl();

    private static final String ERR_INTERNAL = "服务器内部错误，请稍后重试";

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        resp.setCharacterEncoding("UTF-8");

        String idParam = req.getParameter("id");
        if (idParam == null || idParam.trim().isEmpty()) {
            resp.setContentType("application/json; charset=UTF-8");
            resp.setStatus(400);
            resp.getWriter().write(JsonUtil.errorResponse(400, "缺少参数：id"));
            return;
        }

        try {
            int tripId = Integer.parseInt(idParam.trim());
            String text = tripService.exportTripAsText(tripId);

            resp.setContentType("text/plain; charset=UTF-8");
            resp.setHeader("Content-Disposition",
                    "attachment; filename=\"travel_" + tripId + ".txt\"");
            resp.getWriter().write(text);

        } catch (NumberFormatException e) {
            resp.setContentType("application/json; charset=UTF-8");
            resp.setStatus(400);
            resp.getWriter().write(JsonUtil.errorResponse(400, "参数id格式错误"));
        } catch (RuntimeException e) {
            System.err.println("[TripExportServlet] Error: " + e.getMessage());
            e.printStackTrace();
            resp.setContentType("application/json; charset=UTF-8");
            if (e.getMessage() != null && e.getMessage().contains("不存在")) {
                resp.setStatus(404);
                resp.getWriter().write(JsonUtil.errorResponse(404, "行程不存在"));
            } else {
                resp.setStatus(500);
                resp.getWriter().write(JsonUtil.errorResponse(500, ERR_INTERNAL));
            }
        } catch (Exception e) {
            System.err.println("[TripExportServlet] Error: " + e.getMessage());
            e.printStackTrace();
            resp.setContentType("application/json; charset=UTF-8");
            resp.setStatus(500);
            resp.getWriter().write(JsonUtil.errorResponse(500, ERR_INTERNAL));
        }
    }
}
