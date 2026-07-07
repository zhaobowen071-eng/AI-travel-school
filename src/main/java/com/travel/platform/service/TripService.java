package com.travel.platform.service;

import com.travel.platform.entity.Trip;
import com.travel.platform.entity.TripDay;
import java.util.List;

/**
 * Trip business service interface.
 * Responsible for the complete trip generation flow: AI call → JSON parse → persist.
 * Also handles trip CRUD and export operations.
 */
public interface TripService {

    /**
     * Generate a trip via AI and persist it.
     *
     * @param destination destination name
     * @param days        number of days (1-30)
     * @param budget      budget level ("budget"/"standard"/"premium")
     * @param people      people info (e.g. "单人","情侣","家庭","朋友")
     * @return the persisted Trip with generated id
     */
    Trip generateTrip(String destination, int days, String budget, String people);

    /**
     * Paginated list of trips (summary only, no itineraryJson).
     */
    List<Trip> listTrips(int page, int pageSize);

    /**
     * Total trip count for pagination.
     */
    int getTripCount();

    /**
     * Get trip detail with all trip days.
     */
    Trip getTripDetail(int tripId);

    /**
     * Get all trip days for a trip.
     */
    List<TripDay> getTripDays(int tripId);

    /**
     * Full update of a trip (trip metadata + delete old days + insert new days)
     * in a single transaction.
     */
    Trip updateTrip(Trip trip, List<TripDay> newTripDays);

    /**
     * Delete a trip (cascade deletes trip_days via FK).
     */
    void deleteTrip(int tripId);

    /**
     * Export a trip as readable plain text.
     */
    String exportTripAsText(int tripId);
}
