package com.travel.platform.entity;

import java.math.BigDecimal;

/**
 * Trip day entity, mapping to database table `trip_days`.
 */
public class TripDay {

    private int id;
    private int tripId;
    private int dayNumber;
    private String theme;
    private String morningJson;
    private String afternoonJson;
    private String eveningJson;
    private BigDecimal estimatedCost;

    public TripDay() {
    }

    public TripDay(int id, int tripId, int dayNumber, String theme,
                   String morningJson, String afternoonJson, String eveningJson,
                   BigDecimal estimatedCost) {
        this.id = id;
        this.tripId = tripId;
        this.dayNumber = dayNumber;
        this.theme = theme;
        this.morningJson = morningJson;
        this.afternoonJson = afternoonJson;
        this.eveningJson = eveningJson;
        this.estimatedCost = estimatedCost;
    }

    // ---------- Getters and Setters ----------

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getTripId() {
        return tripId;
    }

    public void setTripId(int tripId) {
        this.tripId = tripId;
    }

    public int getDayNumber() {
        return dayNumber;
    }

    public void setDayNumber(int dayNumber) {
        this.dayNumber = dayNumber;
    }

    public String getTheme() {
        return theme;
    }

    public void setTheme(String theme) {
        this.theme = theme;
    }

    public String getMorningJson() {
        return morningJson;
    }

    public void setMorningJson(String morningJson) {
        this.morningJson = morningJson;
    }

    public String getAfternoonJson() {
        return afternoonJson;
    }

    public void setAfternoonJson(String afternoonJson) {
        this.afternoonJson = afternoonJson;
    }

    public String getEveningJson() {
        return eveningJson;
    }

    public void setEveningJson(String eveningJson) {
        this.eveningJson = eveningJson;
    }

    public BigDecimal getEstimatedCost() {
        return estimatedCost;
    }

    public void setEstimatedCost(BigDecimal estimatedCost) {
        this.estimatedCost = estimatedCost;
    }
}
