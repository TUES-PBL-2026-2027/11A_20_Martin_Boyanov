package com.stratlab.app.repository;

import com.stratlab.app.entity.IngestionRunEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IngestionRunRepository extends JpaRepository<IngestionRunEntity, Long> {
}
