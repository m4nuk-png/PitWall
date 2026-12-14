-- =====================================================================
-- PitWall · 05_transacoes.sql
-- Operação crítica: PIT STOP = baixa no estoque de pneus + registro da
-- parada na volta. As duas alterações precisam acontecer juntas (ou
-- nenhuma acontece). Rode depois do 02_dml.sql.
-- =====================================================================

\echo '=== Estado inicial do estoque de HARD (corrida 2) ==='
SELECT p.sigla, e.jogos_disponiveis
FROM estoque_pneu e
JOIN piloto p ON p.id = e.piloto_id
JOIN composto_pneu c ON c.id = e.composto_id
WHERE e.corrida_id = 2 AND c.nome = 'HARD' AND e.piloto_id IN (1, 2)
ORDER BY p.sigla;

-- ---------------------------------------------------------------
-- Cenário 1 · SUCESSO: Andrea Kimi Antonelli (piloto 2) para na volta 20 e
-- coloca HARD. Ele ainda tem 2 jogos.
-- ---------------------------------------------------------------
BEGIN TRANSACTION;

UPDATE estoque_pneu
SET jogos_disponiveis = jogos_disponiveis - 1
WHERE corrida_id = 2 AND piloto_id = 2
  AND composto_id = (SELECT id FROM composto_pneu WHERE nome = 'HARD');

UPDATE volta SET pit_stop = true
WHERE corrida_id = 2 AND piloto_id = 2 AND numero = 20;

COMMIT;
\echo '>>> Cenário 1 confirmado (COMMIT).'

-- ---------------------------------------------------------------
-- Cenário 2 · FALHA: George Russell (piloto 1) tenta parar na volta 19 para
-- colocar HARD, mas não tem mais jogos. O CHECK ck_estoque_nao_negativo rejeita o UPDATE, a
-- transação fica abortada e o ROLLBACK desfaz também a marcação da volta.
-- ---------------------------------------------------------------
\set ON_ERROR_STOP off
BEGIN TRANSACTION;

UPDATE volta SET pit_stop = true
WHERE corrida_id = 2 AND piloto_id = 1 AND numero = 19;

UPDATE estoque_pneu
SET jogos_disponiveis = jogos_disponiveis - 1
WHERE corrida_id = 2 AND piloto_id = 1
  AND composto_id = (SELECT id FROM composto_pneu WHERE nome = 'HARD');
-- ERROR:  new row for relation "estoque_pneu" violates check constraint "ck_estoque_nao_negativo"

ROLLBACK;
\set ON_ERROR_STOP on
\echo '>>> Cenário 2 abortado (ROLLBACK).'

-- ---------------------------------------------------------------
-- Cenário 3 · ROLLBACK manual (dica do enunciado): BEGIN; UPDATE; ROLLBACK;
-- ---------------------------------------------------------------
BEGIN;
UPDATE estoque_pneu SET jogos_disponiveis = 99 WHERE corrida_id = 2 AND piloto_id = 3;
ROLLBACK;

\echo '=== Estado final: ANT perdeu 1 jogo; RUS continua igual ==='
SELECT p.sigla, e.jogos_disponiveis
FROM estoque_pneu e
JOIN piloto p ON p.id = e.piloto_id
JOIN composto_pneu c ON c.id = e.composto_id
WHERE e.corrida_id = 2 AND c.nome = 'HARD' AND e.piloto_id IN (1, 2)
ORDER BY p.sigla;

-- A volta 20 de ANT ficou marcada; a volta 19 de RUS continua sem parada.
SELECT p.sigla, v.numero, v.pit_stop
FROM volta v JOIN piloto p ON p.id = v.piloto_id
WHERE v.corrida_id = 2 AND ((v.piloto_id = 2 AND v.numero = 20) OR (v.piloto_id = 1 AND v.numero = 19))
ORDER BY p.sigla;

-- O UPDATE do cenário 3 foi desfeito: o total de jogos do piloto 3 continua 9.
SELECT sum(jogos_disponiveis) AS total_jogos_piloto3
FROM estoque_pneu WHERE corrida_id = 2 AND piloto_id = 3;
