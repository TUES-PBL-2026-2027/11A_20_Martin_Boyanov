package com.stratlab.app.worker;

import com.stratlab.engine.backtest.BacktestEngine;
import com.stratlab.engine.backtest.BacktestRequest;
import com.stratlab.engine.backtest.BacktestResult;
import com.stratlab.engine.metrics.MetricsCalculator;
import com.stratlab.engine.montecarlo.MonteCarloResult;
import com.stratlab.engine.montecarlo.MonteCarloSimulator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Свързва всяка опашка с нейното изчисление от engine. */
@Configuration(proxyBeanMethods = false)
class ProcessorConfiguration {

    @Bean
    JobProcessor<BacktestRequest, BacktestOutcome> backtestProcessor(BacktestQueue queue, BacktestEngine engine,
                                                                     MetricsCalculator metrics) {
        return new JobProcessor<>("Backtest", queue, request -> {
            BacktestResult result = engine.run(request);
            return new BacktestOutcome(result, metrics.calculateAll(result));
        });
    }

    @Bean
    JobProcessor<MonteCarloInput, MonteCarloResult> monteCarloProcessor(MonteCarloQueue queue) {
        return new JobProcessor<>("Monte Carlo", queue, ProcessorConfiguration::simulate);
    }

    private static MonteCarloResult simulate(MonteCarloInput input) {
        try {
            return new MonteCarloSimulator(input.seed())
                    .simulate(input.curve(), input.simulations(), input.horizonDays());
        } catch (ArithmeticException e) {
            throw new JobFailedException(e.getMessage());   // капиталът расте без граница
        }
    }
}
