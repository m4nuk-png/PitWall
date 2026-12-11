-- =====================================================================
-- PitWall · testes/medir_indices.sql
-- Prova com EXPLAIN ANALYZE que os índices do 03_indices.sql são usados.
-- Tudo roda dentro de uma transação desfeita no final (ROLLBACK):
-- os dados sintéticos e a remoção temporária dos índices não ficam no banco.
-- Uso: psql "$DATABASE_URL" -X -f database/testes/medir_indices.sql
-- =====================================================================
BEGIN;

DROP INDEX IF EXISTS idx_volta_composto;
DROP INDEX IF EXISTS idx_volta_piloto_composto;

-- ~190 mil voltas sintéticas (6.000 por participação), 0,5% com pneu WET.
INSERT INTO volta (corrida_id, piloto_id, numero, setor1_ms, setor2_ms, setor3_ms, composto_id, idade_pneu)
SELECT pa.corrida_id, pa.piloto_id, 1000 + n,
       20000 + n % 500, 33000 + n % 700, 19000 + n % 300,
       CASE WHEN n % 200 = 0 THEN 5 ELSE 1 + n % 3 END,
       n % 40
FROM participacao pa
CROSS JOIN generate_series(1, 6000) AS n;
ANALYZE volta;

\echo '=================== ANTES DOS ÍNDICES ==================='
\echo '--- Consulta 1: voltas com pneu de chuva extrema (WET) ---'
EXPLAIN (ANALYZE, COSTS OFF, TIMING ON, SUMMARY ON)
SELECT id, corrida_id, piloto_id, numero FROM volta WHERE composto_id = 5;

\echo '--- Consulta 2: ritmo de um piloto com SOFT na temporada ---'
EXPLAIN (ANALYZE, COSTS OFF, TIMING ON, SUMMARY ON)
SELECT count(*), avg(setor1_ms + setor2_ms + setor3_ms)
FROM volta WHERE piloto_id = 3 AND composto_id = 1;

CREATE INDEX idx_volta_composto ON volta (composto_id);
CREATE INDEX idx_volta_piloto_composto ON volta (piloto_id, composto_id);
ANALYZE volta;

\echo '=================== DEPOIS DOS ÍNDICES ==================='
\echo '--- Consulta 1: voltas com pneu de chuva extrema (WET) ---'
EXPLAIN (ANALYZE, COSTS OFF, TIMING ON, SUMMARY ON)
SELECT id, corrida_id, piloto_id, numero FROM volta WHERE composto_id = 5;

\echo '--- Consulta 2: ritmo de um piloto com SOFT na temporada ---'
EXPLAIN (ANALYZE, COSTS OFF, TIMING ON, SUMMARY ON)
SELECT count(*), avg(setor1_ms + setor2_ms + setor3_ms)
FROM volta WHERE piloto_id = 3 AND composto_id = 1;

\echo '--- Custo de espaço dos índices ---'
SELECT indexrelname AS indice, pg_size_pretty(pg_relation_size(indexrelid)) AS tamanho
FROM pg_stat_user_indexes WHERE relname = 'volta' ORDER BY indexrelname;

ROLLBACK;
