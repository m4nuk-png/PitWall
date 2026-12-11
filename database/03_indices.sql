-- =====================================================================
-- PitWall · 03_indices.sql
-- Índices para as consultas mais frequentes da API.
-- Observação: PK e UNIQUE já criam índices automaticamente
-- (ex.: usuario.email via uq_usuario_email, usado no login).
-- =====================================================================

-- 1) Índice SIMPLES: filtro de voltas por composto
--    (ex.: "quais voltas foram feitas com pneu de chuva?").
CREATE INDEX IF NOT EXISTS idx_volta_composto
    ON volta (composto_id);

-- 2) Índice COMPOSTO: relatório de ritmo de um piloto por composto ao
--    longo da temporada (WHERE piloto_id = ? AND composto_id = ?).
--    O índice da UNIQUE (corrida_id, piloto_id, numero) não ajuda aqui,
--    porque começa por corrida_id.
CREATE INDEX IF NOT EXISTS idx_volta_piloto_composto
    ON volta (piloto_id, composto_id);

-- 3) Índice COMPOSTO: listagem de corridas filtrada por temporada e status
--    (GET /api/corridas?temporada=2026&status=FINALIZADA).
CREATE INDEX IF NOT EXISTS idx_corrida_temporada_status
    ON corrida (temporada, status);

-- Índice para a FK piloto.equipe_id (filtro ?equipeId= e JOINs).
CREATE INDEX IF NOT EXISTS idx_piloto_equipe
    ON piloto (equipe_id);
