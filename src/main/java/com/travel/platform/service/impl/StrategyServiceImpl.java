package com.travel.platform.service.impl;

import com.travel.platform.dao.StrategyDAO;
import com.travel.platform.dao.impl.StrategyDAOImpl;
import com.travel.platform.entity.Strategy;
import com.travel.platform.service.StrategyService;
import java.util.List;

/**
 * Implementation of StrategyService.
 * Simple pass-through to StrategyDAO for read-only static data.
 */
public class StrategyServiceImpl implements StrategyService {

    private final StrategyDAO strategyDAO;

    public StrategyServiceImpl() {
        this.strategyDAO = new StrategyDAOImpl();
    }

    @Override
    public List<Strategy> listStrategies(int page, int pageSize) {
        if (page < 1) {
            page = 1;
        }
        if (pageSize < 1 || pageSize > 100) {
            pageSize = 10;
        }
        int offset = (page - 1) * pageSize;
        return strategyDAO.findAll(offset, pageSize);
    }

    @Override
    public int getStrategyCount() {
        return strategyDAO.countAll();
    }

    @Override
    public Strategy getStrategyDetail(int strategyId) {
        Strategy strategy = strategyDAO.findById(strategyId);
        if (strategy == null) {
            return null;
        }
        return strategy;
    }
}
