package com.travel.platform.entity;

import java.time.LocalDateTime;

/**
 * Trip entity, mapping to database table `trips`.
 */
public class Trip {

    private int id;
    private String destinationName;
    private int durationDays;
    private String budgetLevel;
    private String peopleInfo;
    private String itineraryJson;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Trip() {
    }

    public Trip(int id, String destinationName, int durationDays, String budgetLevel,
                String peopleInfo, String itineraryJson,
                LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.destinationName = destinationName;
        this.durationDays = durationDays;
        this.budgetLevel = budgetLevel;
        this.peopleInfo = peopleInfo;
        this.itineraryJson = itineraryJson;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    // ---------- Getters and Setters ----------

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getDestinationName() {
        return destinationName;
    }

    public void setDestinationName(String destinationName) {
        this.destinationName = destinationName;
    }

    public int getDurationDays() {
        return durationDays;
    }

    public void setDurationDays(int durationDays) {
        this.durationDays = durationDays;
    }

    public String getBudgetLevel() {
        return budgetLevel;
    }

    public void setBudgetLevel(String budgetLevel) {
        this.budgetLevel = budgetLevel;
    }

    public String getPeopleInfo() {
        return peopleInfo;
    }

    public void setPeopleInfo(String peopleInfo) {
        this.peopleInfo = peopleInfo;
    }

    public String getItineraryJson() {
        return itineraryJson;
    }

    public void setItineraryJson(String itineraryJson) {
        this.itineraryJson = itineraryJson;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
