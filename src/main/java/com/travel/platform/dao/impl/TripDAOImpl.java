package com.travel.platform.dao.impl;

import com.travel.platform.dao.TripDAO;
import com.travel.platform.entity.Trip;
import com.travel.platform.entity.TripDay;
import com.travel.platform.util.DBUtil;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC implementation of TripDAO.
 * All SQL uses PreparedStatement to prevent injection.
 */
public class TripDAOImpl implements TripDAO {

    @Override
    public int insertTrip(Trip trip) {
        String sql = "INSERT INTO trips (destination_name, duration_days, budget_level, "
                + "people_info, itinerary_json, created_at, updated_at) "
                + "VALUES (?, ?, ?, ?, ?, NOW(), NOW())";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, trip.getDestinationName());
            ps.setInt(2, trip.getDurationDays());
            ps.setString(3, trip.getBudgetLevel());
            ps.setString(4, trip.getPeopleInfo());
            ps.setString(5, trip.getItineraryJson());
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    int generatedId = rs.getInt(1);
                    trip.setId(generatedId);
                    return generatedId;
                }
            }
            throw new SQLException("Failed to retrieve generated trip id");
        } catch (SQLException e) {
            throw new RuntimeException("Failed to insert trip: " + e.getMessage(), e);
        }
    }

    @Override
    public void batchInsertTripDays(List<TripDay> tripDays) {
        if (tripDays == null || tripDays.isEmpty()) {
            return;
        }
        String sql = "INSERT INTO trip_days (trip_id, day_number, theme, morning_json, "
                + "afternoon_json, evening_json, estimated_cost) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            for (TripDay day : tripDays) {
                ps.setInt(1, day.getTripId());
                ps.setInt(2, day.getDayNumber());
                ps.setString(3, day.getTheme());
                ps.setString(4, day.getMorningJson());
                ps.setString(5, day.getAfternoonJson());
                ps.setString(6, day.getEveningJson());
                ps.setBigDecimal(7, day.getEstimatedCost());
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to batch insert trip days: " + e.getMessage(), e);
        }
    }

    @Override
    public Trip findById(int tripId) {
        String sql = "SELECT id, destination_name, duration_days, budget_level, "
                + "people_info, itinerary_json, created_at, updated_at FROM trips WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, tripId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapTrip(rs, true);
                }
            }
            return null;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find trip by id: " + e.getMessage(), e);
        }
    }

    @Override
    public List<TripDay> findDaysByTripId(int tripId) {
        String sql = "SELECT id, trip_id, day_number, theme, morning_json, "
                + "afternoon_json, evening_json, estimated_cost "
                + "FROM trip_days WHERE trip_id = ? ORDER BY day_number ASC";
        List<TripDay> days = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, tripId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    days.add(mapTripDay(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find trip days: " + e.getMessage(), e);
        }
        return days;
    }

    @Override
    public List<Trip> findAll(int offset, int pageSize) {
        // Exclude itinerary_json from list query for performance
        String sql = "SELECT id, destination_name, duration_days, budget_level, "
                + "people_info, created_at, updated_at "
                + "FROM trips ORDER BY created_at DESC LIMIT ? OFFSET ?";
        List<Trip> trips = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, pageSize);
            ps.setInt(2, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    trips.add(mapTrip(rs, false));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to list trips: " + e.getMessage(), e);
        }
        return trips;
    }

    @Override
    public int countAll() {
        String sql = "SELECT COUNT(*) FROM trips";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                return rs.getInt(1);
            }
            return 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to count trips: " + e.getMessage(), e);
        }
    }

    @Override
    public int update(Trip trip) {
        try (Connection conn = DBUtil.getConnection()) {
            return update(conn, trip);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update trip: " + e.getMessage(), e);
        }
    }

    @Override
    public int update(Connection conn, Trip trip) throws SQLException {
        String sql = "UPDATE trips SET destination_name = ?, duration_days = ?, "
                + "budget_level = ?, people_info = ?, itinerary_json = ? "
                + "WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, trip.getDestinationName());
            ps.setInt(2, trip.getDurationDays());
            ps.setString(3, trip.getBudgetLevel());
            ps.setString(4, trip.getPeopleInfo());
            ps.setString(5, trip.getItineraryJson());
            ps.setInt(6, trip.getId());
            return ps.executeUpdate();
        }
    }

    @Override
    public int delete(int tripId) {
        String sql = "DELETE FROM trips WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, tripId);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete trip: " + e.getMessage(), e);
        }
    }

    @Override
    public int deleteTripDaysByTripId(int tripId) {
        try (Connection conn = DBUtil.getConnection()) {
            return deleteTripDaysByTripId(conn, tripId);
        } catch (SQLException e) {
            throw new RuntimeException(
                    "Failed to delete trip days: " + e.getMessage(), e);
        }
    }

    @Override
    public int deleteTripDaysByTripId(Connection conn, int tripId) throws SQLException {
        String sql = "DELETE FROM trip_days WHERE trip_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tripId);
            return ps.executeUpdate();
        }
    }

    @Override
    public void batchInsertTripDays(Connection conn, List<TripDay> tripDays)
            throws SQLException {
        if (tripDays == null || tripDays.isEmpty()) {
            return;
        }
        String sql = "INSERT INTO trip_days (trip_id, day_number, theme, morning_json, "
                + "afternoon_json, evening_json, estimated_cost) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (TripDay day : tripDays) {
                ps.setInt(1, day.getTripId());
                ps.setInt(2, day.getDayNumber());
                ps.setString(3, day.getTheme());
                ps.setString(4, day.getMorningJson());
                ps.setString(5, day.getAfternoonJson());
                ps.setString(6, day.getEveningJson());
                ps.setBigDecimal(7, day.getEstimatedCost());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    // ==================== Row Mapping Helpers ====================

    private Trip mapTrip(ResultSet rs, boolean includeItinerary) throws SQLException {
        Trip trip = new Trip();
        trip.setId(rs.getInt("id"));
        trip.setDestinationName(rs.getString("destination_name"));
        trip.setDurationDays(rs.getInt("duration_days"));
        trip.setBudgetLevel(rs.getString("budget_level"));
        trip.setPeopleInfo(rs.getString("people_info"));
        if (includeItinerary) {
            trip.setItineraryJson(rs.getString("itinerary_json"));
        }
        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) {
            trip.setCreatedAt(createdAt.toLocalDateTime());
        }
        Timestamp updatedAt = rs.getTimestamp("updated_at");
        if (updatedAt != null) {
            trip.setUpdatedAt(updatedAt.toLocalDateTime());
        }
        return trip;
    }

    private TripDay mapTripDay(ResultSet rs) throws SQLException {
        TripDay day = new TripDay();
        day.setId(rs.getInt("id"));
        day.setTripId(rs.getInt("trip_id"));
        day.setDayNumber(rs.getInt("day_number"));
        day.setTheme(rs.getString("theme"));
        day.setMorningJson(rs.getString("morning_json"));
        day.setAfternoonJson(rs.getString("afternoon_json"));
        day.setEveningJson(rs.getString("evening_json"));
        BigDecimal cost = rs.getBigDecimal("estimated_cost");
        day.setEstimatedCost(cost);
        return day;
    }
}
