package com.travel.platform.dao;

import com.travel.platform.entity.Strategy;
import java.util.List;

/**
 * Data access interface for the strategies table (read-only, pre-seeded data).
 */
public interface StrategyDAO {

    /**
     * Paginated query for strategies list, ordered by id ASC.
     *
     * @param offset   offset
     * @param pageSize page size
     * @return list of Strategy
     */
    List<Strategy> findAll(int offset, int pageSize);

    /**
     * Count total number of strategies.
     *
     * @return total count
     */
    int countAll();

    /**
     * Find a strategy by its id.
     *
     * @param strategyId strategy id
     * @return Strategy or null if not found
     */
    Strategy findById(int strategyId);
}
