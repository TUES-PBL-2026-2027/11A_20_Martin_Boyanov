package com.stratlab.app.service;

import com.stratlab.app.entity.StrategyConfigEntity;
import com.stratlab.app.entity.UserEntity;
import com.stratlab.app.repository.StrategyConfigRepository;
import com.stratlab.app.repository.UserRepository;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Запазените настройки на стратегии. Всеки потребител вижда и променя само своите. */
@Service
@Transactional(readOnly = true)
public class StrategyConfigService {

    private static final int MAX_NAME_LENGTH = 80;

    private final UserRepository users;
    private final StrategyConfigRepository configs;
    private final StrategyValidator strategyValidator;

    StrategyConfigService(UserRepository users, StrategyConfigRepository configs,
                          StrategyValidator strategyValidator) {
        this.users = users;
        this.configs = configs;
        this.strategyValidator = strategyValidator;
    }

    public List<StrategyConfigEntity> list(Long userId) {
        return configs.findByUserIdOrderByName(userId);
    }

    public StrategyConfigEntity get(Long userId, Long configId) {
        return configs.findByIdAndUserId(configId, userId)
                .orElseThrow(() -> new NotFoundException("Няма такава настройка"));
    }

    @Transactional
    public StrategyConfigEntity create(Long userId, String strategyCode, String name,
                                       Map<String, ? extends Number> parameters) {
        UserEntity user = users.findById(userId)
                .orElseThrow(() -> new NotFoundException("Няма такъв потребител"));
        String validName = validateName(userId, null, name);
        return configs.save(new StrategyConfigEntity(user, strategyCode, validName,
                strategyValidator.validate(strategyCode, parameters)));
    }

    /** Вече пуснатите backtest-и не се променят: те пазят собствена снимка на параметрите. */
    @Transactional
    public StrategyConfigEntity update(Long userId, Long configId, String strategyCode, String name,
                                       Map<String, ? extends Number> parameters) {
        StrategyConfigEntity config = get(userId, configId);
        config.update(strategyCode, validateName(userId, configId, name),
                strategyValidator.validate(strategyCode, parameters));
        return configs.saveAndFlush(config);
    }

    /** Backtest-ите, пуснати от настройката, остават, но вече не сочат към нея. */
    @Transactional
    public void delete(Long userId, Long configId) {
        configs.delete(get(userId, configId));
    }

    private String validateName(Long userId, Long ownId, String name) {
        String trimmed = Names.validate(name, MAX_NAME_LENGTH);
        configs.findByUserIdAndName(userId, trimmed)
                .filter(existing -> !existing.getId().equals(ownId))
                .ifPresent(existing -> {
                    throw new InvalidRequestException("Вече имате настройка с името „" + trimmed + "“");
                });
        return trimmed;
    }
}
