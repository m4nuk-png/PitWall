-- =====================================================================
-- PitWall · 04_seguranca.sql
-- Usuários e permissões (princípio do menor privilégio).
-- Execute como superusuário (ex.: postgres), informando as senhas:
--   psql "$DATABASE_URL" -v ON_ERROR_STOP=1 \
--        -v senha_admin='...' -v senha_analista='...' -v senha_app='...' \
--        -f database/04_seguranca.sql
-- Se as variáveis não forem informadas, o script usa senhas de
-- DEMONSTRAÇÃO LOCAL (nunca use estas senhas em produção).
-- =====================================================================
\if :{?senha_admin}
\else
  \set senha_admin 'admin_local_troque'
\endif
\if :{?senha_analista}
\else
  \set senha_analista 'analista_local_troque'
\endif
\if :{?senha_app}
\else
  \set senha_app 'app_local_troque'
\endif

-- Grupos (roles sem login) -----------------------------------------
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'pitwall_leitura') THEN
        CREATE ROLE pitwall_leitura NOLOGIN;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'pitwall_escrita') THEN
        CREATE ROLE pitwall_escrita NOLOGIN;
    END IF;
END $$;

-- Usuários com login -----------------------------------------------
DROP ROLE IF EXISTS pitwall_admin;
DROP ROLE IF EXISTS pitwall_analista;
DROP ROLE IF EXISTS pitwall_app;
CREATE ROLE pitwall_admin    LOGIN PASSWORD :'senha_admin';
CREATE ROLE pitwall_analista LOGIN PASSWORD :'senha_analista';
CREATE ROLE pitwall_app      LOGIN PASSWORD :'senha_app';

-- Permissões --------------------------------------------------------
REVOKE ALL ON ALL TABLES IN SCHEMA public FROM PUBLIC;
GRANT USAGE ON SCHEMA public TO pitwall_leitura, pitwall_escrita;

-- Leitura: apenas SELECT
GRANT SELECT ON ALL TABLES IN SCHEMA public TO pitwall_leitura;

-- Escrita: leitura + INSERT/UPDATE/DELETE e uso das sequências (IDENTITY)
GRANT pitwall_leitura TO pitwall_escrita;
GRANT INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO pitwall_escrita;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO pitwall_escrita;

-- Admin (leitura, escrita e exclusão) e aplicação (a API) herdam a escrita.
-- Nenhum dos dois é superusuário nem pode alterar a estrutura (DDL).
GRANT pitwall_escrita TO pitwall_admin, pitwall_app;

-- Analista: somente leitura
GRANT pitwall_leitura TO pitwall_analista;

-- =====================================================================
-- Demonstração: o analista consegue ler, mas não consegue apagar.
-- =====================================================================
SET ROLE pitwall_analista;
SELECT current_user AS usuario, count(*) AS equipes_visiveis FROM equipe;

\echo '>>> Tentativa do analista de apagar um registro (deve falhar):'
\set ON_ERROR_STOP off
DELETE FROM volta WHERE id = 1;
-- ERROR:  permission denied for table volta
\set ON_ERROR_STOP on
RESET ROLE;

-- O admin consegue apagar (dentro de uma transação desfeita em seguida).
SET ROLE pitwall_admin;
BEGIN;
DELETE FROM volta WHERE id = 1;
\echo '>>> Admin apagou a volta 1 com sucesso; desfazendo com ROLLBACK.'
ROLLBACK;
RESET ROLE;
