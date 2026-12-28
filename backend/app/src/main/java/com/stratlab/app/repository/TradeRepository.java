package com.stratlab.app.repository;

import com.stratlab.app.entity.TradeEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TradeRepository extends JpaRepository<TradeEntity, Long> {

    List<TradeEntity> findByBacktestIdOrderByTradeDateAscIdAsc(Long backtestId);
}
