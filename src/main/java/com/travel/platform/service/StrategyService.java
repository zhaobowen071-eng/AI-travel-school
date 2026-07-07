package com.travel.platform.service;

import com.travel.platform.entity.Strategy;
import java.util.List;

/**
 * Strategy service interface.
 * Data source: pre-seeded static data in the strategies table.
 */
public interface StrategyService {

    /**
     * Paginated list of strategies.
     */
    List<Strategy> listStrategies(int page, int pageSize);

    /**
     * Total strategy count.
     */
    int getStrategyCount();

    /**
     * Get strategy detail.
     */
    Strategy getStrategyDetail(int strategyId);
}
