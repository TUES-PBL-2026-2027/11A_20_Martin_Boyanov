package com.stratlab.app.service;

import com.stratlab.app.entity.AssetEntity;
import com.stratlab.app.entity.BacktestEntity;
import com.stratlab.app.entity.BacktestMetricsEntity;
import com.stratlab.app.entity.EquityPointEntity;
import com.stratlab.app.entity.StrategyConfigEntity;
import com.stratlab.app.entity.TradeEntity;
import com.stratlab.app.entity.UserEntity;
import com.stratlab.app.repository.AssetRepository;
import com.stratlab.app.repository.BacktestMetricsRepository;
import com.stratlab.app.repository.BacktestRepository;
import com.stratlab.app.repository.EquityPointRepository;
import com.stratlab.app.repository.StrategyConfigRepository;
import com.stratlab.app.repository.TradeRepository;
import com.stratlab.app.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Приема нови backtest-и и показва резултатите. Самото изчисление не е тук: услугата само
 * проверява заявката и я записва в опашката, а worker-ът я изпълнява.
 */
@Service
@Transactional(readOnly = true)
public class BacktestService {

    private static final BigDecimal MAX_CAPITAL = new BigDecimal("1000000000");
    private static final BigDecimal MAX_FIXED_COMMISSION = new BigDecimal("100000");

    private final UserRepository users;
    private final AssetRepository assets;
    private final StrategyConfigRepository configs;
    private final BacktestRepository backtests;
    private final BacktestMetricsRepository metrics;
    private final TradeRepository trades;
    private final EquityPointRepository equityPoints;
    private final StrategyValidator strategyValidator;

    BacktestService(UserRepository users, AssetRepository assets, StrategyConfigRepository configs,
                    BacktestRepository backtests, BacktestMetricsRepository metrics, TradeRepository trades,
                    EquityPointRepository equityPoints, StrategyValidator strategyValidator) {
        this.users = users;
        this.assets = assets;
        this.configs = configs;
        this.backtests = backtests;
        this.metrics = metrics;
        this.trades = trades;
        this.equityPoints = equityPoints;
        this.strategyValidator = strategyValidator;
    }

    /**
     * Проверява заявката и я записва със статус {@code QUEUED}.
     *
     * @throws InvalidRequestException при непозволени данни
     * @throws NotFoundException       ако активът или настройката ги няма
     */
    @Transactional
    public BacktestEntity submit(Long userId, NewBacktest request) {
        UserEntity user = users.findById(userId)
                .orElseThrow(() -> new NotFoundException("Няма такъв потребител"));
        AssetEntity asset = Optional.ofNullable(request.assetId()).flatMap(assets::findById)
                .orElseThrow(() -> new NotFoundException("Няма такъв актив"));
        validatePeriod(request.startDate(), request.endDate());
        validateCapital(request.initialCapital());
        validateCommission(request);

        StrategyConfigEntity config = findConfig(userId, request);
        String strategyCode = config == null ? request.strategyCode() : config.getStrategyCode();
        Map<String, Number> parameters = strategyValidator.validate(strategyCode,
                config == null ? request.parameters() : config.getParameters());

        return backtests.save(new BacktestEntity(user, asset, config, strategyCode, parameters,
                request.startDate(), request.endDate(), request.initialCapital(),
                request.commissionKind(), request.commissionValue()));
    }

    /** Всички backtest-и на потребителя, най-новите са първи. */
    public List<BacktestEntity> history(Long userId) {
        return backtests.findByUserIdOrderByCreatedAtDescIdDesc(userId);
    }

    public BacktestEntity get(Long userId, Long backtestId) {
        return backtests.findByIdAndUserId(backtestId, userId)
                .orElseThrow(() -> new NotFoundException("Няма такъв backtest"));
    }

    /** Празно, докато backtest-ът не завърши успешно. */
    public Optional<BacktestMetricsEntity> metrics(Long userId, Long backtestId) {
        return metrics.findById(get(userId, backtestId).getId());
    }

    public List<TradeEntity> trades(Long userId, Long backtestId) {
        return trades.findByBacktestIdOrderByTradeDateAscIdAsc(get(userId, backtestId).getId());
    }

    public List<EquityPointEntity> equityCurve(Long userId, Long backtestId) {
        return equityPoints.findCurve(get(userId, backtestId).getId());
    }

    private StrategyConfigEntity findConfig(Long userId, NewBacktest request) {
        if (request.strategyConfigId() == null) {
            return null;
        }
        if (request.strategyCode() != null || request.parameters() != null) {
            throw new InvalidRequestException("Изберете или запазена настройка, или стратегия с параметри");
        }
        return configs.findByIdAndUserId(request.strategyConfigId(), userId)
                .orElseThrow(() -> new NotFoundException("Няма такава настройка"));
    }

    private static void validatePeriod(LocalDate start, LocalDate end) {
        if (start == null || end == null || !start.isBefore(end)) {
            throw new InvalidRequestException("Началото на периода трябва да е преди края");
        }
        if (end.isAfter(LocalDate.now(ZoneOffset.UTC))) {
            throw new InvalidRequestException("Краят на периода не може да е в бъдещето");
        }
    }

    private static void validateCapital(BigDecimal capital) {
        if (capital == null || capital.signum() <= 0 || capital.compareTo(MAX_CAPITAL) > 0) {
            throw new InvalidRequestException(
                    "Началният капитал трябва да е положителен и най-много " + MAX_CAPITAL.toPlainString());
        }
        requireDecimals(capital, 2, "Началният капитал");
    }

    private static void validateCommission(NewBacktest request) {
        BigDecimal value = request.commissionValue();
        if (request.commissionKind() == null || value == null) {
            throw new InvalidRequestException("Липсва комисионна");
        }
        requireDecimals(value, 6, "Комисионната");
        try {
            Commissions.toModel(request.commissionKind(), value);
        } catch (IllegalArgumentException e) {
            throw new InvalidRequestException(e.getMessage());
        }
        if (value.compareTo(MAX_FIXED_COMMISSION) > 0) {
            throw new InvalidRequestException("Комисионната е твърде голяма");
        }
    }

    /** Базата би закръглила мълчаливо, а потребителят трябва да знае с какво число се смята. */
    private static void requireDecimals(BigDecimal value, int maxDecimals, String name) {
        if (value.stripTrailingZeros().scale() > maxDecimals) {
            throw new InvalidRequestException(name + " може да има най-много " + maxDecimals
                    + " знака след запетаята");
        }
    }
}
