package com.stratlab.app.repository;

import com.stratlab.app.entity.AssetEntity;
import com.stratlab.app.entity.DataSource;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssetRepository extends JpaRepository<AssetEntity, Long> {

    Optional<AssetEntity> findBySymbolAndSource(String symbol, DataSource source);
}
