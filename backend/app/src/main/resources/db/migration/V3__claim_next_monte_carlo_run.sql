-- =====================================================================
-- Опашката за Monte Carlo: същото като claim_next_backtest() от V1.
-- =====================================================================
-- Взима най-старата чакаща симулация. SKIP LOCKED прескача редовете, заключени от друг worker.
CREATE FUNCTION claim_next_monte_carlo_run() RETURNS bigint LANGUAGE sql AS $$
    UPDATE monte_carlo_runs
    SET    status = 'RUNNING', started_at = now()
    WHERE  id = (
        SELECT id FROM monte_carlo_runs
        WHERE  status = 'QUEUED'
        ORDER  BY created_at, id
        LIMIT  1
        FOR UPDATE SKIP LOCKED
    )
    RETURNING id;
$$;
