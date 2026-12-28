package com.stratlab.app.repository;

import com.stratlab.app.entity.EquityPointEntity;
import com.stratlab.app.entity.EquityPointId;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface EquityPointRepository extends JpaRepository<EquityPointEntity, EquityPointId> {

    /** Кривата на капитала, подредена по дата. */
    @Query("select p from EquityPointEntity p where p.id.backtestId = :backtestId order by p.id.pointDate")
    List<EquityPointEntity> findCurve(Long backtestId);
}
