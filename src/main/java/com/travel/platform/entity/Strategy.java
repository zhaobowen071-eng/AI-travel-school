package com.travel.platform.entity;

/**
 * Strategy entity, mapping to database table `strategies`.
 */
public class Strategy {

    private int id;
    private String destinationName;
    private String country;
    private String description;
    private String overview;
    private String topAttractions;   // JSON array string
    private String culturalTips;
    private String practicalInfo;
    private String imageUrl;

    public Strategy() {
    }

    public Strategy(int id, String destinationName, String country, String description,
                    String overview, String topAttractions, String culturalTips,
                    String practicalInfo, String imageUrl) {
        this.id = id;
        this.destinationName = destinationName;
        this.country = country;
        this.description = description;
        this.overview = overview;
        this.topAttractions = topAttractions;
        this.culturalTips = culturalTips;
        this.practicalInfo = practicalInfo;
        this.imageUrl = imageUrl;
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

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getOverview() {
        return overview;
    }

    public void setOverview(String overview) {
        this.overview = overview;
    }

    public String getTopAttractions() {
        return topAttractions;
    }

    public void setTopAttractions(String topAttractions) {
        this.topAttractions = topAttractions;
    }

    public String getCulturalTips() {
        return culturalTips;
    }

    public void setCulturalTips(String culturalTips) {
        this.culturalTips = culturalTips;
    }

    public String getPracticalInfo() {
        return practicalInfo;
    }

    public void setPracticalInfo(String practicalInfo) {
        this.practicalInfo = practicalInfo;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }
}
