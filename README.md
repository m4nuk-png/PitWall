# 🏁 PitWall · Plataforma de Performance de Pilotos para Construtoras de F1

> **Execução local:** API em `http://localhost:8080` · Swagger em `http://localhost:8080/docs` · Health em `http://localhost:8080/health`
> O projeto roda localmente, sem deploy em nuvem ([por quê](#36-execução-local-sem-deploy)).

![Demonstração da API](docs/demo-api.gif)

O PitWall é uma plataforma para **construtoras de Fórmula 1 acompanharem o desempenho dos seus pilotos**, corrida a corrida. O escopo é enxuto para facilitar a explicação: **3 equipes (Mercedes, Haas e Audi), 2 pilotos por equipe e 2 corridas analisadas (GP de São Paulo e GP da Itália)**. A API recebe a **telemetria de cada volta** (tempos dos três setores, composto e idade do pneu), controla o **estoque de pneus** de cada piloto em cada corrida e registra **pit stops** de forma transacional. Com esses dados, ela gera a **análise de performance de cada piloto em cada corrida**, com melhor volta, volta ideal (soma dos melhores setores), consistência (desvio padrão) e **degradação do pneu em ms por volta** (regressão linear tempo × idade do pneu).

## Mapa das entregas

Este repositório atende a **três entregas**. A tabela abaixo liga cada item pedido no enunciado ao lugar onde ele está no projeto.

### 📘 Banco de Dados · Semana 15: Modelagem Conceitual, Lógica e Normalização → [Seção 1](#1-banco-de-dados--semana-15-modelagem-e-normalização)

| Item do enunciado | Onde está |
| --- | --- |
| Parte 1: MER com entidades, atributos, relacionamentos e cardinalidades | [`docs/mer_conceitual.png`](docs/mer_conceitual.png) · seção 1.1 |
| Parte 2: modelo lógico com PK e FK | [`docs/modelo_logico.png`](docs/modelo_logico.png) · [`docs/pitwall.dbml`](docs/pitwall.dbml) · seção 1.2 |
| Parte 2: normalização 1FN, 2FN e 3FN | seção 1.3 |
| Parte 2: script DDL com `PRIMARY KEY` e `FOREIGN KEY` | [`database/01_ddl.sql`](database/01_ddl.sql) |
| Parte 3: DDL executado e `INSERT INTO` em tabelas relacionadas | [`database/02_dml.sql`](database/02_dml.sql) · [`database/99_testes_integridade.sql`](database/99_testes_integridade.sql) (teste 1) |
| Parte 3 (bônus): erro de FK inexistente e de PK duplicada | [`database/99_testes_integridade.sql`](database/99_testes_integridade.sql) · [saída do PostgreSQL](docs/evidencias/bd/99_testes_integridade.saida.txt) · seção 1.5 |
| Parte 3: desafio da tabela desnormalizada | seção 1.4 |
| Parte 4: reflexão sobre normalização, PK e FK | seção 1.6 |

### 📗 Banco de Dados · Semana 16: Implementação Física, Índices, Segurança e Transações → [Seção 2](#2-banco-de-dados--semana-16-implementação-física)

| Item do enunciado | Onde está |
| --- | --- |
| Parte 1: DDL com PK, FK, `NOT NULL` e `UNIQUE` | [`database/01_ddl.sql`](database/01_ddl.sql) |
| Parte 1: DML com no mínimo 5 registros por tabela principal | [`database/02_dml.sql`](database/02_dml.sql) · [contagens](docs/evidencias/bd/02_dml.saida.txt) · seção 2.1 (equipe fica com 3 de propósito) |
| Parte 2: pelo menos 2 índices (simples e composto) com `EXPLAIN` antes e depois | [`database/03_indices.sql`](database/03_indices.sql) · [`database/testes/medir_indices.sql`](database/testes/medir_indices.sql) · [planos](docs/evidencias/bd/medir_indices.saida.txt) · seção 2.2 |
| Parte 2: usuários Admin e Analista, com o Analista recebendo erro ao apagar | [`database/04_seguranca.sql`](database/04_seguranca.sql) · [saída](docs/evidencias/bd/04_seguranca.saida.txt) · seção 2.3 |
| Parte 3: transação com `BEGIN`/`COMMIT` e teste de falha com `ROLLBACK` | [`database/05_transacoes.sql`](database/05_transacoes.sql) · [saída](docs/evidencias/bd/05_transacoes.saida.txt) · seção 2.4 |
| Parte 4: reflexão sobre excesso de índices e menor privilégio | seção 2.5 |

### 📙 Desenvolvimento de APIs e Backend · Semana 8: Projeto Final da API REST → [Seção 3](#3-api-rest--semana-8-projeto-final)

| Item do enunciado | Onde está |
| --- | --- |
| Parte 1: CRUD básico | [`CrudController`](src/main/java/br/com/pitwall/controller/CrudController.java) e os controllers de Equipe, Piloto, Circuito e Corrida · seção 3.1 |
| Parte 1: tratamento global de exceções com mensagens padronizadas | [`GlobalExceptionHandler`](src/main/java/br/com/pitwall/exception/GlobalExceptionHandler.java) · seção 3.2 |
| Parte 1: paginação e filtros | `listar(...)` nos controllers · seção 3.1 |
| Parte 1: autenticação com JWT | [`security/`](src/main/java/br/com/pitwall/security) · [`SecurityConfig`](src/main/java/br/com/pitwall/config/SecurityConfig.java) · seção 3.3 |
| Parte 1: nenhuma senha ou chave no repositório | [`application.yml`](src/main/resources/application.yml) só com variáveis · [`.env.example`](.env.example) · seção 3.3 |
| Parte 2: coleção Postman com sucesso (cadastro, login, rota protegida) e erros (401, 403, 400, 404) | [`docs/postman/PitWall.postman_collection.json`](docs/postman/PitWall.postman_collection.json) · seção 3.4 |
| Parte 2: evidências (prints e GIF) das requisições | [`docs/evidencias/api/`](docs/evidencias/api) · [`docs/demo-api.gif`](docs/demo-api.gif) · seção 3.5 |
| Parte 3: Swagger/OpenAPI | `http://localhost:8080/docs` ([`OpenApiConfig`](src/main/java/br/com/pitwall/config/OpenApiConfig.java)) |
| Parte 3 (bônus): arquivo `.http` pronto para testar | [`api.http`](api.http) |
| Parte 3: deploy em nuvem | não realizado, a API roda localmente · seção 3.6 |
| Parte 4: reflexão "funciona na minha máquina" × produção | seção 3.8 |

O roteiro da apresentação oral está em [`docs/ROTEIRO_APRESENTACAO.md`](docs/ROTEIRO_APRESENTACAO.md).

## Stack

| Camada | Tecnologia |
| --- | --- |
| Banco | PostgreSQL 16 (Docker) |
| API | Java 21 + Spring Boot 3.5 (Web, Data JPA, Validation, Security) |
| Autenticação | JWT (jjwt) + senhas com BCrypt |
| Documentação | springdoc-openapi: Swagger UI em `/docs` |
| Testes | JUnit 5 + MockMvc (12 testes de integração) e coleção Postman/Newman (41 asserções) |
| Execução | Local: API na porta 8080 e PostgreSQL no Docker |

## Estrutura

Cada classe Java tem uma responsabilidade só, para ficar fácil de achar na apresentação:

```
database/                     scripts SQL numerados (01 DDL, 02 DML, 03 índices, 04 segurança, 05 transações)
src/main/java/br/com/pitwall/
  PitWallApplication.java     ponto de entrada (main)
  model/                      ENTIDADES (uma classe por tabela)
    Equipe, Piloto, Circuito, Corrida, Usuario  +  Entidade (interface com o id)
  repository/                 REPOSITÓRIOS Spring Data (acesso ao banco)
    EquipeRepository, PilotoRepository, CircuitoRepository, CorridaRepository, UsuarioRepository
  controller/                 CONTROLLERS (as rotas HTTP)
    CrudController            base com buscar / criar / atualizar / excluir + paginação
    EquipeController, PilotoController, CircuitoController, CorridaController  (herdam o CRUD)
    AuthController            cadastro, login e /me
    EngenhariaController      grid, voltas, pneus, pit stop e análise
    HealthController          /health
  service/                    SERVIÇOS (regras de negócio)
    AuthService               cadastro, login e ADMIN inicial
    EngenhariaService         grid, telemetria e estoque de pneus
    PitStopService            operação transacional (@Transactional: COMMIT ou ROLLBACK)
    AnaliseService            melhor volta, volta ideal, consistência e degradação
  security/                   JwtService (gera/valida token) e JwtFilter (lê o cabeçalho Authorization)
  exception/                  ApiException, ErroResponse e GlobalExceptionHandler (erros padronizados)
  dto/                        records de entrada e saída (AuthDto, EngenhariaDto, Pagina)
  config/                     SecurityConfig (perfis), OpenApiConfig (Swagger), InicializacaoBanco
src/main/resources/application.yml   configuração (lê o .env)
src/test/java/.../PitWallApiTest.java testes de integração
docs/                         MER, modelo lógico, DBML, coleção Postman, evidências e roteiro do pitch
api.http                      requisições prontas para http://localhost:8080 (bônus)
```

## Como rodar localmente

**Pré-requisitos:** Java 21 e o PostgreSQL rodando no Docker (no meu caso, porta `5433`, banco `projeto final`).

1. **Criar as tabelas e os dados.** Descubra o nome do container com `docker ps` e rode os scripts na ordem:

   ```sh
   CONTAINER=nome-do-container-postgres
   for f in 01_ddl 02_dml 03_indices 04_seguranca 05_transacoes; do
     docker exec -i $CONTAINER psql -U postgres -d "projeto final" -v ON_ERROR_STOP=1 < database/$f.sql
   done
   ```

   Os scripts 01, 02 e 03 também podem ser executados pelo DBeaver (Alt+X). O 04 e o 05 usam comandos do `psql` (`\set`, `\echo`), então rode-os pelo terminal como acima. Para usar senhas próprias nos usuários do banco, acrescente `-v senha_admin=... -v senha_analista=... -v senha_app=...` ao executar o 04.

2. **Configurar o ambiente.** Na raiz do projeto, crie o `.env` a partir do exemplo:

   ```sh
   cp .env.example .env
   ```

   O exemplo já aponta para o Docker local (`127.0.0.1:5433`, banco `projeto final`) com o usuário de aplicação `pitwall_app`, criado no passo 1. A API nunca se conecta com o superusuário `postgres`. Se você rodou o `04_seguranca.sql` com `-v senha_app=...`, troque `DB_PASSWORD`. O Spring Boot lê o `.env` sozinho, e ele não vai para o Git.

3. **Subir a API** (Java 21; o Maven vem junto pelo `mvnw`):

   ```sh
   ./mvnw test             # 12 testes de integração (precisa do .env e dos scripts 01 a 04)
   ./mvnw spring-boot:run  # http://localhost:8080/docs
   ```

   **No IntelliJ:** abra a pasta do projeto, espere o Maven importar e clique em ▶ na classe `PitWallApplication`. Não é preciso configurar variáveis na IDE: a classe [`ArquivoEnv`](src/main/java/br/com/pitwall/config/ArquivoEnv.java) encontra o `.env` na raiz do projeto ao iniciar (o console mostra `[PitWall] Configuração carregada de .../.env`). Se aparecer `Arquivo .env não encontrado`, rode `cp .env.example .env` na raiz. Na primeira inicialização, a API cria o usuário ADMIN com o e-mail e a senha do `.env`.

> Sem o banco do Docker Desktop? `docker compose up -d --build` sobe um PostgreSQL novo e a API já configurada (defina `JWT_SECRET` e `ADMIN_PASSWORD` no `.env`; a API fica em `http://localhost:8080`).

---

## 1. Banco de Dados · Semana 15 (modelagem e normalização)

> **Entregável:** Banco de Dados · Semana 15. **Arquivos:** [`docs/mer_conceitual.png`](docs/mer_conceitual.png), [`docs/modelo_logico.png`](docs/modelo_logico.png), [`docs/pitwall.dbml`](docs/pitwall.dbml), [`database/01_ddl.sql`](database/01_ddl.sql), [`database/02_dml.sql`](database/02_dml.sql) e [`database/99_testes_integridade.sql`](database/99_testes_integridade.sql).

### 1.1 Modelo conceitual (MER)

![MER conceitual](docs/mer_conceitual.png)

| Entidade | Descrição |
| --- | --- |
| **Equipe** | Construtora (Mercedes, Haas, Audi) com sede, chefe e fornecedor de unidade de potência |
| **Piloto** | Pertence a uma equipe; sigla e número são únicos |
| **Circuito** | Pista real com extensão e número de curvas |
| **Corrida** | Etapa de uma temporada, disputada em um circuito |
| **Participação** | Entidade associativa piloto × corrida (posição de largada e resultado) |
| **Volta** | Telemetria: três setores, composto, idade do pneu e se houve pit stop |
| **Composto de pneu** | SOFT, MEDIUM, HARD, INTERMEDIATE e WET |
| **Usuário** | Quem acessa a API (ADMIN ou ENGENHEIRO) |

| Relacionamento | Cardinalidade |
| --- | --- |
| Equipe **possui** Piloto | 1:N |
| Circuito **sedia** Corrida | 1:N |
| Piloto **participa** de Corrida | **N:N** → tabela `participacao` |
| Participação **registra** Volta | 1:N |
| Composto **é usado** em Volta | 1:N |
| Participação **recebe estoque** de Composto | **N:N** → tabela `estoque_pneu` |

### 1.2 Modelo lógico

![Modelo lógico](docs/modelo_logico.png)

Fonte editável no [dbdiagram.io](https://dbdiagram.io): [`docs/pitwall.dbml`](docs/pitwall.dbml). DDL completo: [`database/01_ddl.sql`](database/01_ddl.sql).

| Tabela | Chave primária | Chaves estrangeiras |
| --- | --- | --- |
| `equipe` | `id` | — |
| `piloto` | `id` | `equipe_id → equipe` |
| `circuito` | `id` | — |
| `composto_pneu` | `id` | — |
| `corrida` | `id` | `circuito_id → circuito` |
| `participacao` | **(`corrida_id`, `piloto_id`)** | `corrida_id → corrida`, `piloto_id → piloto` |
| `estoque_pneu` | **(`corrida_id`, `piloto_id`, `composto_id`)** | `(corrida_id, piloto_id) → participacao`, `composto_id → composto_pneu` |
| `volta` | `id` | `(corrida_id, piloto_id) → participacao`, `composto_id → composto_pneu` |
| `usuario` | `id` | — |

Os dois relacionamentos N:N viraram tabelas associativas cuja PK é a junção das FKs. A FK composta de `volta` garante que só existe volta de um piloto que está no grid daquela corrida.

### 1.3 Normalização aplicada

| Forma normal | Como o PitWall atende |
| --- | --- |
| **1FN** (valores atômicos) | Os tempos de setor ficam em três colunas (`setor1_ms`, `setor2_ms`, `setor3_ms`), não em uma lista "20100/36100/17100". Cada volta é uma linha, sem grupos repetidos de colunas. |
| **2FN** (sem dependência parcial) | Em `participacao` (PK `corrida_id + piloto_id`), a posição de largada depende da corrida **e** do piloto. O nome do piloto depende só de `piloto_id`, por isso fica em `piloto`. Em `estoque_pneu`, `jogos_disponiveis` depende dos três campos da PK. |
| **3FN** (sem dependência transitiva) | A sede da equipe depende da equipe, não do piloto, e fica em `equipe`. A cor e o tipo do pneu dependem do composto e ficam em `composto_pneu`. O **tempo total da volta** não é armazenado: ele é a soma dos setores e é calculado na view `vw_volta` (mesma regra do `Valor_Total` do enunciado). |

### 1.4 Desafio de normalização: a planilha do engenheiro

Antes do banco, a equipe anotava tudo em uma planilha com uma linha por volta:

| Corrida | Piloto | Sigla | Equipe | Sede da equipe | Volta | Setores (ms) | Pneu | Cor do pneu | Tempo total |
| --- | --- | --- | --- | --- | ---: | --- | --- | --- | ---: |
| GP de São Paulo | George Russell | RUS | Mercedes | Reino Unido | 1 | 19350/32890/19260 | SOFT | Vermelho | 71500 |
| GP de São Paulo | George Russell | RUS | Mercedes | Reino Unido | 2 | 19310/32870/19300 | SOFT | Vermelho | 71480 |
| GP de São Paulo | Andrea Kimi Antonelli | ANT | Mercedes | **Inglaterra** | 1 | 19400/32950/19180 | MEDIUM | Amarelo | 71530 |

Anomalias dessa tabela:

- **Inserção:** não dá para cadastrar um piloto reserva ou um composto novo sem inventar uma volta.
- **Atualização:** a sede da Mercedes aparece em centenas de linhas. Na terceira linha ela já está escrita diferente ("Inglaterra"), e corrigir uma linha só deixa a equipe com duas sedes. Se alguém corrigir um setor e esquecer o total, o tempo fica errado.
- **Exclusão:** apagar as voltas de um piloto que abandonou na volta 1 apaga também o único registro dele e da equipe.

Aplicando as regras até a 3FN, a planilha virou as tabelas `equipe`, `piloto`, `corrida`, `participacao`, `composto_pneu` e `volta`. Cada fato fica em um único lugar: a sede é corrigida com um `UPDATE` em uma linha de `equipe`, a cor do pneu vive em `composto_pneu` e o tempo total é sempre recalculado pela view `vw_volta` a partir dos setores.

### 1.5 Execução e prova das FKs (tarefa de casa + bônus)

O script [`99_testes_integridade.sql`](database/99_testes_integridade.sql) insere dados válidos em tabelas relacionadas e depois tenta quebrar as regras. Cada teste roda em `BEGIN/ROLLBACK`. Saída completa: [`docs/evidencias/bd/99_testes_integridade.saida.txt`](docs/evidencias/bd/99_testes_integridade.saida.txt).

```text
--- 2. FK inexistente: piloto em equipe 999 (violação de integridade referencial) ---
ERROR:  insert or update on table "piloto" violates foreign key constraint "fk_piloto_equipe"
DETAIL:  Key (equipe_id)=(999) is not present in table "equipe".
--- 3. PK composta duplicada: mesma participação duas vezes ---
ERROR:  duplicate key value violates unique constraint "pk_participacao"
DETAIL:  Key (corrida_id, piloto_id)=(1, 1) already exists.
--- 5. FK composta: volta de um piloto que não participou da corrida 3 ---
ERROR:  insert or update on table "volta" violates foreign key constraint "fk_volta_participacao"
--- 6. FK com RESTRICT: apagar equipe que ainda tem pilotos ---
ERROR:  update or delete on table "equipe" violates foreign key constraint "fk_piloto_equipe" on table "piloto"
```

### 1.6 Reflexão

**Por que a normalização até a 3FN é crucial para evitar anomalias de inserção, atualização e exclusão?**
Porque ela garante que cada fato seja guardado uma única vez, na tabela da entidade a que ele pertence. Sem redundância, não há cópias que possam divergir: corrigir a sede de uma equipe é uma única atualização, cadastrar um piloto não depende de existir uma volta e apagar uma volta não leva junto o cadastro do piloto. Na planilha desnormalizada, cada uma dessas operações deixava o dado inconsistente.

**Qual o papel da PK e da FK na integridade dos dados?**
A PK identifica cada registro de forma única e impede duplicados (por exemplo, o mesmo piloto inscrito duas vezes na mesma corrida). A FK garante a integridade referencial: o banco recusa uma volta de um piloto que não está no grid ou um piloto de uma equipe inexistente, e impede apagar uma equipe que ainda tem pilotos. Assim, nenhum relacionamento fica "órfão", mesmo que a aplicação tenha um bug.

---

## 2. Banco de Dados · Semana 16 (implementação física)

> **Entregável:** Banco de Dados · Semana 16. **Arquivos:** os scripts numerados da pasta [`database/`](database), executados na ordem 01 → 05, e as saídas do PostgreSQL em [`docs/evidencias/bd/`](docs/evidencias/bd).

### 2.1 Ordem de execução

| # | Script | O que faz | Saída |
| --- | --- | --- | --- |
| 1 | [`01_ddl.sql`](database/01_ddl.sql) | 9 tabelas + view, com PK, FK, `NOT NULL`, `UNIQUE` e `CHECK` | — |
| 2 | [`02_dml.sql`](database/02_dml.sql) | 3 equipes (Mercedes, Haas e Audi) com 2 pilotos cada, 5 circuitos, 5 compostos e 5 corridas no calendário. **Só 2 corridas são analisadas**: GP de São Paulo (finalizada, 71 voltas) e GP da Itália (em andamento, até a volta 20). São 12 participações, 60 estoques e 513 voltas | [saída](docs/evidencias/bd/02_dml.saida.txt) |
| 3 | [`03_indices.sql`](database/03_indices.sql) | índices simples e compostos | [EXPLAIN](docs/evidencias/bd/medir_indices.saida.txt) |
| 4 | [`04_seguranca.sql`](database/04_seguranca.sql) | usuários `pitwall_admin`, `pitwall_analista` e `pitwall_app` | [saída](docs/evidencias/bd/04_seguranca.saida.txt) |
| 5 | [`05_transacoes.sql`](database/05_transacoes.sql) | pit stop com `COMMIT` e falha com `ROLLBACK` | [saída](docs/evidencias/bd/05_transacoes.saida.txt) |

A telemetria do `02_dml.sql` segue um modelo simples de engenharia de pista: tempo base do circuito + ritmo do piloto + efeito do composto + degradação por idade do pneu − ganho pelo consumo de combustível. Equipes, pilotos e circuitos são reais; **os tempos de volta são simulados** para fins didáticos.

**Sobre o mínimo de 5 registros por tabela principal.** O tema pede exatamente 3 equipes e 2 corridas analisadas, então a regra foi atendida assim:

| Tabela | Registros | Como fica |
| --- | ---: | --- |
| `equipe` | 3 | Abaixo de 5 **de propósito**: a plataforma acompanha só as construtoras Mercedes, Haas e Audi. Inventar equipes extras só para bater a contagem mudaria o escopo pedido. O teste 1 do [`99_testes_integridade.sql`](database/99_testes_integridade.sql) mostra que a tabela aceita novos cadastros normalmente. |
| `piloto` | 6 | 2 por equipe |
| `circuito` e `corrida` | 5 cada | 2 corridas com telemetria (São Paulo e Itália) e 3 corridas **só no calendário** (AGENDADAS, sem voltas). A análise usa apenas as 2 primeiras. |
| `composto_pneu` | 5 | SOFT, MEDIUM, HARD, INTERMEDIATE e WET |
| `participacao`, `estoque_pneu`, `volta` | 12, 60 e 513 | geradas para as 2 corridas analisadas |

### 2.2 Índices

| Índice | Tipo | Consulta atendida |
| --- | --- | --- |
| `idx_volta_composto` | simples | voltas por composto (ex.: quem andou de pneu de chuva) |
| `idx_volta_piloto_composto` | composto | ritmo de um piloto com um composto na temporada |
| `idx_corrida_temporada_status` | composto | `GET /api/corridas?temporada=2026&status=FINALIZADA` |
| `idx_piloto_equipe` | simples | filtro `?equipeId=` e JOINs piloto → equipe |
| `uq_usuario_email` | único (automático) | busca por e-mail no login |

O script [`testes/medir_indices.sql`](database/testes/medir_indices.sql) gera 72 mil voltas sintéticas (6 mil por participação) dentro de uma transação, mede com `EXPLAIN ANALYZE` antes e depois e desfaz tudo no final:

| Consulta | Antes | Depois | Plano |
| --- | ---: | ---: | --- |
| Voltas com pneu WET | 3,88 ms | 0,15 ms | `Seq Scan` → `Bitmap Index Scan on idx_volta_composto` |
| Ritmo de um piloto com SOFT | 4,37 ms | 1,42 ms | `Seq Scan` → `Bitmap Index Scan on idx_volta_piloto_composto` |

Os dois índices ocuparam cerca de 520 kB cada nessa carga. Tempos de uma execução local.

### 2.3 Usuários e permissões

| Usuário do SGBD | Permissões | Uso |
| --- | --- | --- |
| `pitwall_admin` | `SELECT`, `INSERT`, `UPDATE`, `DELETE` | administração dos dados |
| `pitwall_analista` | somente `SELECT` | relatórios e BI |
| `pitwall_app` | `SELECT`, `INSERT`, `UPDATE`, `DELETE` (sem DDL) | conexão da API, no lugar do `postgres` |

Demonstração no próprio script ([saída completa](docs/evidencias/bd/04_seguranca.saida.txt)):

```text
     usuario      | equipes_visiveis
------------------+------------------
 pitwall_analista |                3
>>> Tentativa do analista de apagar um registro (deve falhar):
ERROR:  permission denied for table volta
```

### 2.4 Transação crítica: pit stop

Um pit stop precisa **dar baixa em um jogo de pneus** e **marcar a volta como parada**. As duas alterações acontecem juntas ou nenhuma acontece. O `CHECK (jogos_disponiveis >= 0)` funciona como o "saldo insuficiente" do exemplo bancário.

```text
=== Estado inicial do estoque de HARD (corrida 2, GP da Itália) ===
 ANT | 2
 RUS | 0
>>> Cenário 1 confirmado (COMMIT).                    -- ANT para e coloca HARD
ERROR:  new row for relation "estoque_pneu" violates check constraint "ck_estoque_nao_negativo"
>>> Cenário 2 abortado (ROLLBACK).                    -- RUS não tem HARD
=== Estado final: ANT perdeu 1 jogo; RUS continua igual ===
 ANT | 1
 RUS | 0
 ANT | volta 20 | pit_stop = t
 RUS | volta 19 | pit_stop = f    -- a marcação da volta também foi desfeita
```

A API faz a mesma operação em `POST /api/corridas/{id}/pit-stops`, na classe [`PitStopService`](src/main/java/br/com/pitwall/service/PitStopService.java): o método tem `@Transactional` (o Spring abre a transação, faz `COMMIT` no fim e `ROLLBACK` em qualquer exceção) e usa `SELECT ... FOR UPDATE` para dois engenheiros não usarem o mesmo jogo ao mesmo tempo.

### 2.5 Reflexão

**Qual é o impacto de criar índices em excesso?**
Índices aceleram a leitura, mas cada um é uma estrutura extra que o banco precisa manter. Toda inserção de volta atualiza todos os índices da tabela `volta`, então cada índice a mais deixa a gravação da telemetria mais lenta e ocupa disco e memória (na medição, `uq_volta_numero` chegou a 5 MB). Índices que nenhuma consulta usa só trazem custo, e o otimizador ainda perde tempo avaliando-os. Por isso cada índice do PitWall corresponde a uma consulta real da API.

**Por que o princípio do menor privilégio é fundamental?**
Porque limita o estrago de um erro ou de um ataque. O analista só lê: mesmo que rode um `DELETE` por engano, o banco recusa. A API usa `pitwall_app`, que não pode criar nem apagar tabelas; se alguém conseguir explorar uma falha na aplicação, não ganha os poderes do superusuário `postgres`. É o mesmo raciocínio de não dar a um estagiário a permissão de apagar a tabela de clientes.

---

## 3. API REST · Semana 8 (projeto final)

> **Entregável:** Desenvolvimento de APIs e Backend · Semana 8. **Arquivos:** código Java em [`src/main/java/br/com/pitwall/`](src/main/java/br/com/pitwall), testes em [`src/test/`](src/test/java/br/com/pitwall), coleção Postman em [`docs/postman/`](docs/postman), arquivo [`api.http`](api.http) e evidências em [`docs/evidencias/api/`](docs/evidencias/api).

### 3.1 Endpoints

| Método | Rota | Perfil |
| --- | --- | --- |
| `POST` | `/api/auth/cadastro` | público (cria ENGENHEIRO) |
| `POST` | `/api/auth/login` | público |
| `GET` | `/api/auth/me` | autenticado |
| `GET` | `/api/equipes` · `/pilotos` · `/circuitos` · `/corridas` (paginação, ordenação e filtros) | autenticado |
| `GET` | `/api/{recurso}/{id}` | autenticado |
| `POST` `PUT` `DELETE` | `/api/{recurso}` e `/api/{recurso}/{id}` | **ADMIN** |
| `GET` `POST` | `/api/corridas/{id}/participacoes` | leitura: autenticado · escrita: ADMIN |
| `GET` `POST` | `/api/corridas/{id}/voltas` | leitura: autenticado · escrita: ADMIN ou ENGENHEIRO |
| `GET` | `/api/corridas/{id}/pneus` | autenticado |
| `POST` | `/api/corridas/{id}/pit-stops` | ADMIN ou ENGENHEIRO |
| `GET` | `/api/corridas/{id}/analise` | autenticado |
| `GET` | `/api/compostos` | autenticado |
| `GET` | `/health`, `/docs`, `/openapi.json` | público |

**Paginação:** `?pagina=1&tamanho=10&ordenarPor=nome&direcao=asc`. A resposta traz `conteudo`, `pagina`, `tamanho`, `totalElementos` e `totalPaginas`.
**Filtros:** equipes (`nome`, `paisSede`), pilotos (`equipeId`, `nacionalidade`, `nome`), circuitos (`pais`), corridas (`temporada`, `status`, `circuitoId`), voltas (`pilotoId`, `compostoId`, `pitStop`).

### 3.2 Tratamento global de erros

Todas as falhas passam por uma única classe ([`GlobalExceptionHandler`](src/main/java/br/com/pitwall/exception/GlobalExceptionHandler.java), com `@RestControllerAdvice`) e saem no mesmo formato. Os erros 401 e 403 da camada de segurança usam o mesmo formato ([`SecurityConfig`](src/main/java/br/com/pitwall/config/SecurityConfig.java)). Erros do PostgreSQL são traduzidos: duplicado → 409, FK inexistente → 400, exclusão com vínculos → 409, `CHECK` → 400.

```json
{
  "status": 404,
  "erro": "Not Found",
  "mensagem": "Piloto 9999 não encontrado",
  "caminho": "/api/pilotos/9999",
  "timestamp": "2026-12-11T18:05:27.969Z"
}
```

### 3.3 Segurança

- Nenhuma credencial no código: o [`application.yml`](src/main/resources/application.yml) só tem `${VARIAVEIS}`, preenchidas pelo `.env` (local) ou pelo painel da nuvem. O `.env` está no `.gitignore`.
- A API recusa iniciar sem `JWT_SECRET` de pelo menos 32 caracteres.
- Senhas com BCrypt; o login responde a mesma mensagem para e-mail inexistente e senha errada; o hash nunca sai na resposta (`@JsonIgnore`).
- Perfis com `@PreAuthorize` em cada rota: leitura para qualquer usuário logado, escrita nos cadastros só para ADMIN, telemetria e pit stop para ADMIN ou ENGENHEIRO.
- O cadastro público só cria ENGENHEIRO. O ADMIN é criado pelas variáveis `ADMIN_EMAIL` e `ADMIN_PASSWORD`.
- Todas as consultas SQL são parametrizadas (`?`), o que evita SQL injection.

### 3.4 Testes

| Tipo | Arquivo | Resultado |
| --- | --- | --- |
| Integração (`./mvnw test`) | [`PitWallApiTest.java`](src/test/java/br/com/pitwall/PitWallApiTest.java) | 12 de 12 passando · [saída](docs/evidencias/api/testes-automatizados.txt) |
| Coleção Postman | [`docs/postman/PitWall.postman_collection.json`](docs/postman/PitWall.postman_collection.json) | 24 requisições, 41 asserções · [execução no Newman](docs/evidencias/api/newman-execucao.txt) |
| Arquivo `.http` (bônus) | [`api.http`](api.http) | URL base `http://localhost:8080` |

Para rodar a coleção: importe o arquivo no Postman, preencha a variável `adminSenha` da coleção (a mesma `ADMIN_PASSWORD` do `.env`) e use **Run collection**. A `baseUrl` já é `http://localhost:8080`. Pelo terminal: `npx newman run docs/postman/PitWall.postman_collection.json --env-var adminSenha=SUA_SENHA`.

### 3.5 Evidências

| Fluxo | Status | Print |
| --- | :---: | --- |
| Swagger | — | [00-swagger.png](docs/evidencias/api/00-swagger.png) |
| Cadastro | 201 | [01-cadastro-201.png](docs/evidencias/api/01-cadastro-201.png) |
| Login (token) | 200 | [02-login-200.png](docs/evidencias/api/02-login-200.png) |
| Rota protegida | 200 | [03-rota-protegida-200.png](docs/evidencias/api/03-rota-protegida-200.png) |
| Sem token | 401 | [04-sem-token-401.png](docs/evidencias/api/04-sem-token-401.png) |
| Perfil errado | 403 | [05-perfil-errado-403.png](docs/evidencias/api/05-perfil-errado-403.png) |
| Dados inválidos | 400 | [06-dados-invalidos-400.png](docs/evidencias/api/06-dados-invalidos-400.png) |
| Recurso inexistente | 404 | [07-nao-encontrado-404.png](docs/evidencias/api/07-nao-encontrado-404.png) |
| Paginação e filtro | 200 | [08-paginacao-filtros-200.png](docs/evidencias/api/08-paginacao-filtros-200.png) |
| Pit stop sem pneu (ROLLBACK) | 409 | [09-pit-stop-sem-pneu-409.png](docs/evidencias/api/09-pit-stop-sem-pneu-409.png) |
| Análise de performance | 200 | [10-analise-performance-200.png](docs/evidencias/api/10-analise-performance-200.png) |

<p align="center"><img src="docs/evidencias/api/05-perfil-errado-403.png" width="48%"> <img src="docs/evidencias/api/09-pit-stop-sem-pneu-409.png" width="48%"></p>

### 3.6 Execução local (sem deploy)

A API **não foi publicada em nuvem**: ela é demonstrada rodando localmente em `http://localhost:8080`, com o Swagger em `http://localhost:8080/docs`, conectada ao PostgreSQL do Docker.

Motivos da decisão:

- **Banco sob controle.** O banco já roda no Docker, com os scripts 01 a 05 aplicados e os usuários de menor privilégio (`pitwall_app`, `pitwall_analista`) da Semana 16. Os bancos gratuitos de nuvem hibernam e expiram depois de algumas semanas, o que poderia derrubar a demonstração.
- **Demonstração previsível.** Rodando local, não há "cold start" de plano gratuito nem dependência da rede da instituição durante a apresentação.
- **Pronto para publicar.** O [`Dockerfile`](Dockerfile) e o [`docker-compose.yml`](docker-compose.yml) sobem API e banco em contêineres, e toda a configuração vem de variáveis de ambiente. Publicar depois exige só um serviço que rode Docker e as mesmas variáveis do `.env.example`.

Para testar, siga [Como rodar localmente](#como-rodar-localmente) e use o Swagger, a coleção do Postman ou o [`api.http`](api.http), todos apontando para `http://localhost:8080`.

### 3.7 Arquitetura

```
Cliente (Swagger, Postman, .http, front-end)
        │  HTTP + JWT (localhost:8080)
        ▼
JwtFilter ──► SecurityConfig (401 sem token) ──► @PreAuthorize (403 perfil errado)
        ▼
Controller  (rotas, @Valid nos dados de entrada -> 400)
        ▼
Service     (regras de negócio, @Transactional no pit stop)
        ▼
Repository  (Spring Data JPA nos cadastros, JdbcTemplate nas consultas de engenharia)
        ▼
PostgreSQL  (usuário pitwall_app; tabelas 3FN, view vw_volta, índices)

GlobalExceptionHandler transforma qualquer exceção no JSON de erro padronizado (400, 401, 403, 404, 409).
```

### 3.8 Reflexão

**Qual a diferença entre "funciona na minha máquina" e "está pronto para produção"?**
Na máquina do desenvolvedor tudo é previsível: o banco está ao lado, só existe um usuário, as senhas estão no `.env` local e ninguém tenta mandar dados estranhos. Em produção a API está na internet, atrás de um proxy, conectada a um banco que pode estar hibernando, recebendo requisições simultâneas de usuários diferentes e, às vezes, maliciosas. Estar pronto para produção significa que a configuração vem do ambiente e não do código, que entradas inválidas viram erros 400, 401, 403 e 404 previsíveis em vez de um 500, que operações concorrentes (como dois pit stops disputando o último jogo de pneus) são protegidas por transações e travas, e que existe um `/health` para monitorar.

**Por que a tríade Documentação, Testes e Deploy separa um projeto de estudante de um profissional?**
O Swagger permite que outra pessoa use a API sem ler o código. Os testes automatizados e a coleção do Postman provam que os fluxos funcionam e continuam funcionando depois de cada mudança, inclusive os casos de erro. O deploy mostra que o sistema roda fora do ambiente perfeito do desenvolvedor. Neste projeto a API ficou local, mas foi preparada para isso: configuração só por variáveis de ambiente, Dockerfile e docker-compose, health check e usuário de banco sem privilégios de administrador. Juntos, eles tornam o sistema previsível, verificável e utilizável por terceiros, que é o que uma equipe de engenharia (de software ou de F1) espera de uma ferramenta em que vai confiar no dia da corrida.
