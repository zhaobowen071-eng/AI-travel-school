package com.travel.platform.service;

/**
 * AI trip generation service interface.
 * Calls DeepSeek API to generate structured itinerary JSON.
 */
public interface AIService {

    /**
     * Call DeepSeek API to generate itinerary JSON.
     *
     * @param destination destination name
     * @param days        number of days
     * @param budget      budget level
     * @param people      people info
     * @return clean, validated itinerary JSON string
     * @throws RuntimeException if AI call fails, times out, or returns invalid JSON
     */
    String generateItinerary(String destination, int days, String budget, String people);
}
