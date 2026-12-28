package com.stratlab.app.repository;

import com.stratlab.app.entity.PriceBarEntity;
import com.stratlab.app.entity.PriceBarId;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PriceBarRepository extends JpaRepository<PriceBarEntity, PriceBarId> {

    /** Цените за периода (включително двата края), подредени по дата. */
    @Query("""
            select b from PriceBarEntity b
            where b.id.assetId = :assetId and b.id.barDate between :from and :to
            order by b.id.barDate""")
    List<PriceBarEntity> findPeriod(Long assetId, LocalDate from, LocalDate to);
}
