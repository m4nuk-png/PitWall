# Roteiro das apresentações

## Banco de Dados · pitch de 3 minutos

| Tempo | O que mostrar |
| --- | --- |
| 0:00 a 0:30 | Problema: a equipe registrava voltas em planilha (README, seção 1.4) e sofria anomalias de inserção, atualização e exclusão. |
| 0:30 a 1:15 | `docs/mer_conceitual.png` e `docs/modelo_logico.png`: entidades, cardinalidades e os dois N:N que viraram `participacao` e `estoque_pneu` com PK composta. Tempo total calculado na view `vw_volta` (3FN). |
| 1:15 a 2:00 | Rodar `99_testes_integridade.sql` e `04_seguranca.sql`: FK inexistente, PK duplicada e o analista recebendo `permission denied`. |
| 2:00 a 2:45 | `05_transacoes.sql`: pit stop com COMMIT e falha com ROLLBACK. Tabela de índices (9,4 ms → 0,24 ms). |
| 2:45 a 3:00 | Fechamento: integridade garantida pelo banco, não só pela aplicação. |

## API · apresentação de 10 minutos

Cinco minutos antes, abra `https://<deploy>/health` para acordar a API e o banco.

| Tempo | O que mostrar |
| --- | --- |
| 0:00 a 1:00 | Contexto: muro dos boxes de F1. README com link do deploy e GIF. |
| 1:00 a 2:30 | Arquitetura (README 3.7): Express, middlewares de JWT/perfil/validação, CRUD genérico, handler global de erros, PostgreSQL com usuário `pitwall_app`. |
| 2:30 a 5:00 | Swagger em produção: cadastro → login → Authorize → `GET /api/auth/me` → listagem paginada com filtro. |
| 5:00 a 7:00 | Erros planejados no Swagger ou Postman: 401 sem token, 403 engenheiro excluindo equipe, 400 dados inválidos, 404 piloto 9999. |
| 7:00 a 8:30 | Engenharia: `GET /api/corridas/1/analise` (volta ideal, degradação SOFT ≈ 55 ms/volta vs HARD ≈ 10 ms/volta) e pit stop sem pneu → 409 com ROLLBACK. |
| 8:30 a 9:30 | Qualidade: `npm test` (21 testes) e Run collection no Postman (41 asserções). Variáveis de ambiente, nenhuma senha no repositório. |
| 9:30 a 10:00 | Reflexão: "funciona na minha máquina" vs produção. |
