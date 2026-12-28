package com.stratlab.app.service;

import com.stratlab.app.entity.BacktestEntity;
import com.stratlab.app.entity.ComparisonEntity;
import com.stratlab.app.entity.JobStatus;
import com.stratlab.app.entity.UserEntity;
import com.stratlab.app.repository.BacktestRepository;
import com.stratlab.app.repository.ComparisonRepository;
import com.stratlab.app.repository.UserRepository;
import java.util.HashSet;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Сравнения на 2 до 5 завършени backtest-а на един и същ потребител. */
@Service
@Transactional(readOnly = true)
public class ComparisonService {

    private static final int MIN_ITEMS = 2;
    private static final int MAX_ITEMS = 5;
    private static final int MAX_NAME_LENGTH = 80;

    private final UserRepository users;
    private final BacktestRepository backtests;
    private final ComparisonRepository comparisons;

    ComparisonService(UserRepository users, BacktestRepository backtests, ComparisonRepository comparisons) {
        this.users = users;
        this.backtests = backtests;
        this.comparisons = comparisons;
    }

    /** Редът на {@code backtestIds} е редът на показване. */
    @Transactional
    public ComparisonEntity create(Long userId, String name, List<Long> backtestIds) {
        UserEntity user = users.findById(userId)
                .orElseThrow(() -> new NotFoundException("Няма такъв потребител"));
        if (backtestIds.size() < MIN_ITEMS || backtestIds.size() > MAX_ITEMS) {
            throw new InvalidRequestException(
                    "Сравняват се от " + MIN_ITEMS + " до " + MAX_ITEMS + " backtest-а");
        }
        if (new HashSet<>(backtestIds).size() != backtestIds.size()) {
            throw new InvalidRequestException("Един backtest не може да се добави два пъти");
        }
        ComparisonEntity comparison = new ComparisonEntity(user, Names.validate(name, MAX_NAME_LENGTH));
        for (Long backtestId : backtestIds) {
            // Търси се само сред backtest-ите на потребителя. Базата пази същото правило с външен ключ.
            BacktestEntity backtest = backtests.findByIdAndUserId(backtestId, userId)
                    .orElseThrow(() -> new NotFoundException("Няма такъв backtest: " + backtestId));
            if (backtest.getStatus() != JobStatus.DONE) {
                throw new InvalidRequestException("Backtest " + backtestId + " още не е завършил успешно");
            }
            comparison.add(backtest);
        }
        return comparisons.save(comparison);
    }

    public List<ComparisonEntity> list(Long userId) {
        return comparisons.findByUserIdOrderByCreatedAtDescIdDesc(userId);
    }

    public ComparisonEntity get(Long userId, Long comparisonId) {
        return comparisons.findByIdAndUserId(comparisonId, userId)
                .orElseThrow(() -> new NotFoundException("Няма такова сравнение"));
    }

    @Transactional
    public void delete(Long userId, Long comparisonId) {
        comparisons.delete(get(userId, comparisonId));
    }
}
