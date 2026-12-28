package com.stratlab.app.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.stratlab.app.DatabaseTest;
import com.stratlab.app.entity.StrategyTypeEntity;
import com.stratlab.app.repository.StrategyTypeRepository;
import com.stratlab.engine.strategy.ParameterSpec;
import com.stratlab.engine.strategy.StrategyDescriptor;
import com.stratlab.engine.strategy.StrategyFactory;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Каталогът в базата (от него ще се рисуват формите) и engine описват едни и същи параметри. */
@DatabaseTest
class StrategyCatalogTest {

    @Autowired
    private StrategyTypeRepository strategyTypes;
    @Autowired
    private StrategyFactory factory;

    @Test
    void databaseAndEngineAgree() {
        Map<String, Object> inDatabase = strategyTypes.findAll().stream()
                .collect(Collectors.toMap(StrategyTypeEntity::getCode, type -> asDoubles(type.getParameterSchema())));
        Map<String, Object> inEngine = factory.available().stream()
                .collect(Collectors.toMap(StrategyDescriptor::code, StrategyCatalogTest::describe));

        assertThat(inEngine).isEqualTo(inDatabase);
    }

    private static Map<String, Map<String, Object>> describe(StrategyDescriptor strategy) {
        Map<String, Map<String, Object>> parameters = new LinkedHashMap<>();
        for (ParameterSpec spec : strategy.parameters()) {
            Map<String, Object> description = new LinkedHashMap<>();
            description.put("type", spec.type().name().toLowerCase());
            description.put("min", spec.min());
            description.put("default", spec.defaultValue());
            if (spec.hasMax()) {
                description.put("max", spec.max());
            }
            parameters.put(spec.name(), description);
        }
        return parameters;
    }

    /** В JSON-а границите са цели числа (Integer), а в engine са double. */
    private static Map<String, Map<String, Object>> asDoubles(Map<String, Map<String, Object>> schema) {
        Map<String, Map<String, Object>> converted = new LinkedHashMap<>();
        schema.forEach((name, description) -> {
            Map<String, Object> copy = new LinkedHashMap<>(description);
            copy.replaceAll((key, value) -> value instanceof Number number ? number.doubleValue() : value);
            converted.put(name, copy);
        });
        return converted;
    }
}
