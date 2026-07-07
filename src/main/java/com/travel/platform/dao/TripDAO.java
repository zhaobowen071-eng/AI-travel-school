package com.travel.platform.dao;

import com.travel.platform.entity.Trip;
import com.travel.platform.entity.TripDay;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Data access interface for trips and trip_days tables.
 */
public interface TripDAO {

    /**
     * Insert a trip record. The trip's id will be set to the auto-generated value.
     *
     * @param trip trip object (id ignored, will be set after insert)
     * @return generated trip id
     */
    int insertTrip(Trip trip);

    /**
     * Batch insert trip day records for a specific trip.
     *
     * @param tripDays list of TripDay objects
     */
    void batchInsertTripDays(List<TripDay> tripDays);

    /**
     * Find a trip by its id.
     *
     * @param tripId trip id
     * @return Trip or null if not found
     */
    Trip findById(int tripId);

    /**
     * Find all trip days for a given trip, ordered by day_number ASC.
     *
     * @param tripId trip id
     * @return list of TripDay
     */
    List<TripDay> findDaysByTripId(int tripId);

    /**
     * Paginated query for trips list, ordered by created_at DESC.
     * itineraryJson is NOT included in the result for performance.
     *
     * @param offset   offset
     * @param pageSize page size
     * @return list of Trip (without itineraryJson)
     */
    List<Trip> findAll(int offset, int pageSize);

    /**
     * Count total number of trips.
     *
     * @return total count
     */
    int countAll();

    /**
     * Update trip metadata (destination_name, duration_days, budget_level,
     * people_info, itinerary_json). Updated_at is auto-set by DB.
     *
     * @param trip trip with updated values
     * @return number of rows affected
     */
    int update(Trip trip);

    /**
     * Update trip metadata using a caller-supplied connection (for transactions).
     *
     * @param conn connection (must be managed by caller)
     * @param trip trip with updated values
     * @return number of rows affected
     * @throws SQLException on database error
     */
    int update(Connection conn, Trip trip) throws SQLException;

    /**
     * Delete a trip by id. trip_days are cascade-deleted by FK constraint.
     *
     * @param tripId trip id
     * @return number of rows affected
     */
    int delete(int tripId);

    /**
     * Explicitly delete all trip_days for a trip.
     * Useful within transactions when FK cascade is not sufficient.
     *
     * @param tripId trip id
     * @return number of trip_days deleted
     */
    int deleteTripDaysByTripId(int tripId);

    /**
     * Explicitly delete all trip_days for a trip using a caller-supplied connection.
     *
     * @param conn   connection (must be managed by caller)
     * @param tripId trip id
     * @return number of trip_days deleted
     * @throws SQLException on database error
     */
    int deleteTripDaysByTripId(Connection conn, int tripId) throws SQLException;

    /**
     * Batch insert trip day records using a caller-supplied connection.
     *
     * @param conn     connection (must be managed by caller)
     * @param tripDays list of TripDay objects
     * @throws SQLException on database error
     */
    void batchInsertTripDays(Connection conn, List<TripDay> tripDays) throws SQLException;
}
