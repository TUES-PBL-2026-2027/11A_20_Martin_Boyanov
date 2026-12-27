-- =====================================================================
-- Каталог на стратегиите (задължителни данни, Flyway V2__seed_strategy_types.sql)
-- =====================================================================
INSERT INTO strategy_types (code, name, description, parameter_schema) VALUES
('BUY_AND_HOLD', 'Купи и дръж',
 'Купува с целия капитал в първия ден и държи до края. Еталон за сравнение.',
 '{}'),
('DCA', 'Редовни вноски (DCA)',
 'Купува за фиксирана сума на всеки N дни, докато има наличен капитал.',
 '{"amount":       {"type": "number",  "min": 1,  "default": 100},
   "intervalDays": {"type": "integer", "min": 1,  "max": 365, "default": 30}}'),
('SMA_CROSSOVER', 'Пресичане на пълзящи средни',
 'Купува, когато бързата SMA пресече бавната отдолу нагоре; продава при обратното.',
 '{"fast": {"type": "integer", "min": 2, "max": 200, "default": 50},
   "slow": {"type": "integer", "min": 5, "max": 400, "default": 200}}'),
('RSI_MEAN_REVERSION', 'Връщане към средното по RSI',
 'Купува, когато RSI падне под долния праг; продава, когато се вдигне над горния.',
 '{"period":     {"type": "integer", "min": 2,  "max": 50, "default": 14},
   "oversold":   {"type": "number",  "min": 1,  "max": 50, "default": 30},
   "overbought": {"type": "number",  "min": 50, "max": 99, "default": 70}}');
