-- =====================================================================
-- PitWall · 99_testes_integridade.sql  (Semana 15 · Bônus)
-- Demonstra que PK, FK, UNIQUE e CHECK bloqueiam dados inválidos.
-- Cada teste roda dentro de BEGIN/ROLLBACK, então o banco não muda.
-- =====================================================================
\set ON_ERROR_STOP off

\echo '--- 1. Inserção válida em tabelas relacionadas (equipe -> piloto) ---'
BEGIN;
INSERT INTO equipe (nome, pais_sede, chefe_equipe, unidade_potencia)
VALUES ('Equipe Teste', 'Brasil', 'Fulano', 'Aurora V6');
INSERT INTO piloto (equipe_id, nome, sigla, numero, nacionalidade, data_nascimento)
VALUES (currval(pg_get_serial_sequence('equipe', 'id')), 'Piloto Teste', 'TST', 98, 'Brasil', '2004-01-01');
SELECT p.nome, e.nome AS equipe FROM piloto p JOIN equipe e ON e.id = p.equipe_id WHERE p.sigla = 'TST';
ROLLBACK;

\echo '--- 2. FK inexistente: piloto em equipe 999 (violação de integridade referencial) ---'
BEGIN;
INSERT INTO piloto (equipe_id, nome, sigla, numero, nacionalidade, data_nascimento)
VALUES (999, 'Piloto Órfão', 'ORF', 97, 'Brasil', '2004-01-01');
ROLLBACK;

\echo '--- 3. PK composta duplicada: mesma participação duas vezes ---'
BEGIN;
INSERT INTO participacao (corrida_id, piloto_id, posicao_largada) VALUES (1, 1, 20);
ROLLBACK;

\echo '--- 4. UNIQUE: duas voltas número 1 para o mesmo piloto na mesma corrida ---'
BEGIN;
INSERT INTO volta (corrida_id, piloto_id, numero, setor1_ms, setor2_ms, setor3_ms, composto_id)
VALUES (1, 1, 1, 20000, 33000, 19000, 1);
ROLLBACK;

\echo '--- 5. FK composta: volta de um piloto que não participou da corrida 3 ---'
BEGIN;
INSERT INTO volta (corrida_id, piloto_id, numero, setor1_ms, setor2_ms, setor3_ms, composto_id)
VALUES (3, 10, 1, 20000, 33000, 19000, 1);
ROLLBACK;

\echo '--- 6. FK com RESTRICT: apagar equipe que ainda tem pilotos ---'
BEGIN;
DELETE FROM equipe WHERE id = 1;
ROLLBACK;

\echo '--- 7. CHECK: setor com tempo negativo ---'
BEGIN;
INSERT INTO volta (corrida_id, piloto_id, numero, setor1_ms, setor2_ms, setor3_ms, composto_id)
VALUES (2, 1, 30, -1, 33000, 19000, 1);
ROLLBACK;

\set ON_ERROR_STOP on
