package com.stratlab.app.service;

import com.stratlab.engine.backtest.BacktestEngine;
import com.stratlab.engine.metrics.MetricsCalculator;
import com.stratlab.engine.strategy.StrategyFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Свързва engine със Spring. Самият engine не знае за Spring, затова обектите му се създават тук. */
@Configuration(proxyBeanMethods = false)
class EngineConfiguration {

    @Bean
    StrategyFactory strategyFactory() {
        return new StrategyFactory();
    }

    @Bean
    BacktestEngine backtestEngine() {
        return new BacktestEngine();
    }

    @Bean
    MetricsCalculator metricsCalculator() {
        return MetricsCalculator.standard();
    }
}
