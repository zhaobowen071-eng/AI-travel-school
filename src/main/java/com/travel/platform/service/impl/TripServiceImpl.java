package com.travel.platform.service.impl;

import com.travel.platform.dao.TripDAO;
import com.travel.platform.dao.impl.TripDAOImpl;
import com.travel.platform.entity.Trip;
import com.travel.platform.entity.TripDay;
import com.travel.platform.service.AIService;
import com.travel.platform.service.TripService;
import com.travel.platform.util.DBUtil;
import com.travel.platform.util.JsonUtil;
import com.travel.platform.util.TextExportUtil;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Implementation of TripService.
 * Orchestrates the complete trip generation flow:
 * AI call → JSON parse → build entities → transaction save.
 */
public class TripServiceImpl implements TripService {

    private final TripDAO tripDAO;
    private final AIService aiService;

    public TripServiceImpl() {
        this.tripDAO = new TripDAOImpl();
        this.aiService = new AIServiceImpl();
    }

    @Override
    public Trip generateTrip(String destination, int days, String budget, String people) {
        // 1. Validate parameters
        validateParams(destination, days, budget, people);

        // 2. Call AI to generate itinerary JSON
        System.out.println("[TripService] Starting trip generation: destination="
                + destination + ", days=" + days + ", budget=" + budget + ", people=" + people);
        String itineraryJson = aiService.generateItinerary(destination, days, budget, people);

        // 3. Parse AI response
        Map<String, Object> root = JsonUtil.parseObject(itineraryJson);

        // 4. Build Trip entity
        Trip trip = new Trip();
        trip.setDestinationName(destination);
        trip.setDurationDays(days);
        trip.setBudgetLevel(budget);
        trip.setPeopleInfo(people != null ? people : "单人");
        trip.setItineraryJson(itineraryJson);

        // 5. Build TripDay entities from AI response
        List<TripDay> tripDays = buildTripDays(root, days);

        // 6. Persist with transaction
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);

            // Insert trip and get generated id
            int tripId = insertTripInTransaction(conn, trip);
            trip.setId(tripId);

            // Set tripId on all days and batch insert using transaction connection
            for (TripDay day : tripDays) {
                day.setTripId(tripId);
            }
            tripDAO.batchInsertTripDays(conn, tripDays);

            conn.commit();
            System.out.println("[TripService] Trip generated successfully, id=" + tripId);

            // Re-read trip to get timestamps
            Trip savedTrip = tripDAO.findById(tripId);
            return savedTrip;

        } catch (Exception e) {
            rollbackQuietly(conn);
            throw new RuntimeException("行程生成失败: " + e.getMessage(), e);
        } finally {
            closeQuietly(conn);
        }
    }

    @Override
    public List<Trip> listTrips(int page, int pageSize) {
        int offset = (page - 1) * pageSize;
        return tripDAO.findAll(offset, pageSize);
    }

    @Override
    public int getTripCount() {
        return tripDAO.countAll();
    }

    @Override
    public Trip getTripDetail(int tripId) {
        Trip trip = tripDAO.findById(tripId);
        if (trip == null) {
            return null;
        }
        return trip;
    }

    @Override
    public List<TripDay> getTripDays(int tripId) {
        return tripDAO.findDaysByTripId(tripId);
    }

    @Override
    public Trip updateTrip(Trip trip, List<TripDay> newTripDays) {
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);

            // 1. Update trip metadata using transaction connection
            int updated = tripDAO.update(conn, trip);
            if (updated == 0) {
                rollbackQuietly(conn);
                throw new RuntimeException("行程不存在");
            }

            // 2. Delete old trip days using transaction connection
            tripDAO.deleteTripDaysByTripId(conn, trip.getId());

            // 3. Insert new trip days using transaction connection
            if (newTripDays != null && !newTripDays.isEmpty()) {
                for (TripDay day : newTripDays) {
                    day.setTripId(trip.getId());
                }
                tripDAO.batchInsertTripDays(conn, newTripDays);
            }

            conn.commit();
            System.out.println("[TripService] Trip updated successfully, id=" + trip.getId());
            return tripDAO.findById(trip.getId());

        } catch (Exception e) {
            rollbackQuietly(conn);
            throw new RuntimeException("行程更新失败: " + e.getMessage(), e);
        } finally {
            closeQuietly(conn);
        }
    }

    @Override
    public void deleteTrip(int tripId) {
        // FK ON DELETE CASCADE handles trip_days
        int affected = tripDAO.delete(tripId);
        if (affected == 0) {
            throw new RuntimeException("行程不存在，无法删除");
        }
        System.out.println("[TripService] Trip deleted, id=" + tripId);
    }

    @Override
    public String exportTripAsText(int tripId) {
        Trip trip = tripDAO.findById(tripId);
        if (trip == null) {
            throw new RuntimeException("行程不存在");
        }
        List<TripDay> tripDays = tripDAO.findDaysByTripId(tripId);
        return TextExportUtil.format(trip, tripDays);
    }

    // ==================== Private Helpers ====================

    private void validateParams(String destination, int days, String budget, String people) {
        if (destination == null || destination.trim().isEmpty()) {
            throw new IllegalArgumentException("目的地不能为空");
        }
        if (destination.trim().length() > 100) {
            throw new IllegalArgumentException("目的地名称过长（最多100字符）");
        }
        if (days < 1 || days > 30) {
            throw new IllegalArgumentException("出行天数必须在1-30之间");
        }
        if (budget == null || budget.trim().isEmpty()) {
            throw new IllegalArgumentException("预算等级不能为空");
        }
        String budgetLower = budget.trim().toLowerCase();
        if (!"budget".equals(budgetLower) && !"standard".equals(budgetLower)
                && !"premium".equals(budgetLower)) {
            throw new IllegalArgumentException(
                    "预算等级无效，必须是 budget / standard / premium");
        }
        if (people != null && people.trim().length() > 50) {
            throw new IllegalArgumentException("出行人群描述过长（最多50字符）");
        }
    }

    /**
     * Build TripDay list from AI response JSON.
     * Maps AI JSON field "day" to TripDay.dayNumber, "morning"/"afternoon"/"evening"
     * objects to JSON strings.
     */
    @SuppressWarnings("unchecked")
    private List<TripDay> buildTripDays(Map<String, Object> root, int expectedDays) {
        List<TripDay> tripDays = new ArrayList<>();

        Object daysObj = root.get("days");
        if (!(daysObj instanceof List)) {
            throw new RuntimeException("AI返回数据格式错误：缺少days数组");
        }

        List<Object> daysList = (List<Object>) daysObj;
        int dayCount = Math.min(daysList.size(), expectedDays);

        for (int i = 0; i < dayCount; i++) {
            Object dayObj = daysList.get(i);
            if (!(dayObj instanceof Map)) {
                continue;
            }
            Map<String, Object> dayMap = (Map<String, Object>) dayObj;

            TripDay tripDay = new TripDay();
            tripDay.setTripId(0); // Will be set after trip insert

            // AI JSON uses "day" field, entity uses dayNumber
            Object dayNum = dayMap.get("day");
            if (dayNum instanceof Number) {
                tripDay.setDayNumber(((Number) dayNum).intValue());
            } else {
                tripDay.setDayNumber(i + 1);
            }

            tripDay.setTheme(getString(dayMap, "theme", "第" + tripDay.getDayNumber() + "天"));

            // Serialize time slot objects to JSON strings
            tripDay.setMorningJson(slotToJson(dayMap, "morning"));
            tripDay.setAfternoonJson(slotToJson(dayMap, "afternoon"));
            tripDay.setEveningJson(slotToJson(dayMap, "evening"));

            // Estimated cost
            Object cost = dayMap.get("estimatedCost");
            if (cost instanceof Number) {
                tripDay.setEstimatedCost(
                        BigDecimal.valueOf(((Number) cost).doubleValue()));
            } else {
                tripDay.setEstimatedCost(BigDecimal.ZERO);
            }

            tripDays.add(tripDay);
        }

        return tripDays;
    }

    private String slotToJson(Map<String, Object> dayMap, String slotKey) {
        Object slot = dayMap.get(slotKey);
        if (slot == null) {
            return "{\"attractions\":[],\"activities\":[],\"tips\":\"\"}";
        }
        return JsonUtil.toJson(slot);
    }

    private String getString(Map<String, Object> map, String key, String defaultValue) {
        Object value = map.get(key);
        if (value instanceof String && !((String) value).isEmpty()) {
            return (String) value;
        }
        if (value != null) {
            return value.toString();
        }
        return defaultValue;
    }

    // ==================== Transaction Helpers ====================

    private int insertTripInTransaction(Connection conn, Trip trip) throws SQLException {
        // Use same connection for the insert
        String sql = "INSERT INTO trips (destination_name, duration_days, budget_level, "
                + "people_info, itinerary_json, created_at, updated_at) "
                + "VALUES (?, ?, ?, ?, ?, NOW(), NOW())";
        try (java.sql.PreparedStatement ps = conn.prepareStatement(sql,
                java.sql.Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, trip.getDestinationName());
            ps.setInt(2, trip.getDurationDays());
            ps.setString(3, trip.getBudgetLevel());
            ps.setString(4, trip.getPeopleInfo());
            ps.setString(5, trip.getItineraryJson());
            ps.executeUpdate();

            try (java.sql.ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
            throw new SQLException("Failed to retrieve generated trip id");
        }
    }

    private void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
                System.err.println("[TripService] Transaction rolled back.");
            } catch (SQLException e) {
                System.err.println("[TripService] Error during rollback: " + e.getMessage());
            }
        }
    }

    private void closeQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.setAutoCommit(true);
                conn.close();
            } catch (SQLException e) {
                System.err.println("[TripService] Error closing connection: " + e.getMessage());
            }
        }
    }
}
