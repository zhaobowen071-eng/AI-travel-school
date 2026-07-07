package com.travel.platform.dao.impl;

import com.travel.platform.dao.StrategyDAO;
import com.travel.platform.entity.Strategy;
import com.travel.platform.util.DBUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC implementation of StrategyDAO.
 * All SQL uses PreparedStatement to prevent injection.
 */
public class StrategyDAOImpl implements StrategyDAO {

    @Override
    public List<Strategy> findAll(int offset, int pageSize) {
        // List query: exclude large text fields (overview, cultural_tips, practical_info)
        // for performance. Only include fields needed for list display.
        String sql = "SELECT id, destination_name, country, description, "
                + "image_url FROM strategies ORDER BY id ASC LIMIT ? OFFSET ?";
        List<Strategy> strategies = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, pageSize);
            ps.setInt(2, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Strategy s = new Strategy();
                    s.setId(rs.getInt("id"));
                    s.setDestinationName(rs.getString("destination_name"));
                    s.setCountry(rs.getString("country"));
                    s.setDescription(rs.getString("description"));
                    s.setImageUrl(rs.getString("image_url"));
                    strategies.add(s);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to list strategies: " + e.getMessage(), e);
        }
        return strategies;
    }

    @Override
    public int countAll() {
        String sql = "SELECT COUNT(*) FROM strategies";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                return rs.getInt(1);
            }
            return 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to count strategies: " + e.getMessage(), e);
        }
    }

    @Override
    public Strategy findById(int strategyId) {
        String sql = "SELECT id, destination_name, country, description, "
                + "overview, top_attractions, cultural_tips, practical_info, image_url "
                + "FROM strategies WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, strategyId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Strategy s = new Strategy();
                    s.setId(rs.getInt("id"));
                    s.setDestinationName(rs.getString("destination_name"));
                    s.setCountry(rs.getString("country"));
                    s.setDescription(rs.getString("description"));
                    s.setOverview(rs.getString("overview"));
                    s.setTopAttractions(rs.getString("top_attractions"));
                    s.setCulturalTips(rs.getString("cultural_tips"));
                    s.setPracticalInfo(rs.getString("practical_info"));
                    s.setImageUrl(rs.getString("image_url"));
                    return s;
                }
            }
            return null;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find strategy: " + e.getMessage(), e);
        }
    }
}
