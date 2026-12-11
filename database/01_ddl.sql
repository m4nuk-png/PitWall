-- =====================================================================
-- PitWall · 01_ddl.sql
-- Criação das tabelas do modelo lógico (3FN) com PK, FK, NOT NULL,
-- UNIQUE e CHECK. Execute conectado ao banco do projeto, por exemplo:
--   psql "$DATABASE_URL" -v ON_ERROR_STOP=1 -f database/01_ddl.sql
-- =====================================================================
BEGIN;

-- ---------------------------------------------------------------
-- Cadastros base
-- ---------------------------------------------------------------
CREATE TABLE equipe (
    id               bigint GENERATED ALWAYS AS IDENTITY,
    nome             varchar(80)  NOT NULL,
    pais_sede        varchar(60)  NOT NULL,
    chefe_equipe     varchar(80)  NOT NULL,
    unidade_potencia varchar(60)  NOT NULL,
    CONSTRAINT pk_equipe PRIMARY KEY (id),
    CONSTRAINT uq_equipe_nome UNIQUE (nome)
);

CREATE TABLE piloto (
    id              bigint GENERATED ALWAYS AS IDENTITY,
    equipe_id       bigint       NOT NULL,
    nome            varchar(80)  NOT NULL,
    sigla           char(3)      NOT NULL,
    numero          smallint     NOT NULL,
    nacionalidade   varchar(60)  NOT NULL,
    data_nascimento date         NOT NULL,
    CONSTRAINT pk_piloto PRIMARY KEY (id),
    CONSTRAINT fk_piloto_equipe FOREIGN KEY (equipe_id) REFERENCES equipe (id),
    CONSTRAINT uq_piloto_sigla  UNIQUE (sigla),
    CONSTRAINT uq_piloto_numero UNIQUE (numero),
    CONSTRAINT ck_piloto_sigla  CHECK (sigla ~ '^[A-Z]{3}$'),
    CONSTRAINT ck_piloto_numero CHECK (numero BETWEEN 1 AND 99)
);

CREATE TABLE circuito (
    id             bigint GENERATED ALWAYS AS IDENTITY,
    nome           varchar(80)  NOT NULL,
    pais           varchar(60)  NOT NULL,
    cidade         varchar(60)  NOT NULL,
    extensao_m     integer      NOT NULL,
    numero_curvas  smallint     NOT NULL,
    CONSTRAINT pk_circuito PRIMARY KEY (id),
    CONSTRAINT uq_circuito_nome UNIQUE (nome),
    CONSTRAINT ck_circuito_extensao CHECK (extensao_m > 0),
    CONSTRAINT ck_circuito_curvas   CHECK (numero_curvas > 0)
);

-- Tabela de domínio: a cor e o tipo dependem do composto, não da volta (3FN).
CREATE TABLE composto_pneu (
    id     smallint GENERATED ALWAYS AS IDENTITY,
    nome   varchar(20) NOT NULL,
    cor    varchar(20) NOT NULL,
    tipo   varchar(10) NOT NULL,
    CONSTRAINT pk_composto_pneu PRIMARY KEY (id),
    CONSTRAINT uq_composto_nome UNIQUE (nome),
    CONSTRAINT ck_composto_tipo CHECK (tipo IN ('SLICK', 'CHUVA'))
);

CREATE TABLE corrida (
    id            bigint GENERATED ALWAYS AS IDENTITY,
    circuito_id   bigint       NOT NULL,
    nome          varchar(100) NOT NULL,
    temporada     smallint     NOT NULL,
    rodada        smallint     NOT NULL,
    data_corrida  date         NOT NULL,
    total_voltas  smallint     NOT NULL,
    status        varchar(15)  NOT NULL DEFAULT 'AGENDADA',
    CONSTRAINT pk_corrida PRIMARY KEY (id),
    CONSTRAINT fk_corrida_circuito FOREIGN KEY (circuito_id) REFERENCES circuito (id),
    CONSTRAINT uq_corrida_temporada_rodada UNIQUE (temporada, rodada),
    CONSTRAINT ck_corrida_rodada  CHECK (rodada > 0),
    CONSTRAINT ck_corrida_voltas  CHECK (total_voltas > 0),
    CONSTRAINT ck_corrida_status  CHECK (status IN ('AGENDADA', 'EM_ANDAMENTO', 'FINALIZADA'))
);

-- ---------------------------------------------------------------
-- N:N corrida x piloto  ->  tabela associativa com PK composta
-- ---------------------------------------------------------------
CREATE TABLE participacao (
    corrida_id       bigint      NOT NULL,
    piloto_id        bigint      NOT NULL,
    posicao_largada  smallint    NOT NULL,
    posicao_final    smallint,
    status_final     varchar(12),
    CONSTRAINT pk_participacao PRIMARY KEY (corrida_id, piloto_id),
    CONSTRAINT fk_participacao_corrida FOREIGN KEY (corrida_id) REFERENCES corrida (id) ON DELETE CASCADE,
    CONSTRAINT fk_participacao_piloto  FOREIGN KEY (piloto_id)  REFERENCES piloto (id),
    CONSTRAINT uq_participacao_grid UNIQUE (corrida_id, posicao_largada),
    CONSTRAINT ck_participacao_largada CHECK (posicao_largada > 0),
    CONSTRAINT ck_participacao_final   CHECK (posicao_final IS NULL OR posicao_final > 0),
    CONSTRAINT ck_participacao_status  CHECK (status_final IS NULL OR status_final IN ('CLASSIFICADO', 'DNF', 'DSQ'))
);

-- Jogos de pneus disponíveis para cada piloto em cada corrida.
-- O CHECK (>= 0) impede "estoque negativo" e é a base do teste de transação.
CREATE TABLE estoque_pneu (
    corrida_id         bigint   NOT NULL,
    piloto_id          bigint   NOT NULL,
    composto_id        smallint NOT NULL,
    jogos_disponiveis  smallint NOT NULL,
    CONSTRAINT pk_estoque_pneu PRIMARY KEY (corrida_id, piloto_id, composto_id),
    CONSTRAINT fk_estoque_participacao FOREIGN KEY (corrida_id, piloto_id)
        REFERENCES participacao (corrida_id, piloto_id) ON DELETE CASCADE,
    CONSTRAINT fk_estoque_composto FOREIGN KEY (composto_id) REFERENCES composto_pneu (id),
    CONSTRAINT ck_estoque_nao_negativo CHECK (jogos_disponiveis >= 0)
);

-- Telemetria por volta. O tempo total NÃO é armazenado (seria dependência
-- transitiva dos setores); ele é calculado na view vw_volta.
CREATE TABLE volta (
    id           bigint GENERATED ALWAYS AS IDENTITY,
    corrida_id   bigint    NOT NULL,
    piloto_id    bigint    NOT NULL,
    numero       smallint  NOT NULL,
    setor1_ms    integer   NOT NULL,
    setor2_ms    integer   NOT NULL,
    setor3_ms    integer   NOT NULL,
    composto_id  smallint  NOT NULL,
    idade_pneu   smallint  NOT NULL DEFAULT 0,
    pit_stop     boolean   NOT NULL DEFAULT false,
    CONSTRAINT pk_volta PRIMARY KEY (id),
    CONSTRAINT fk_volta_participacao FOREIGN KEY (corrida_id, piloto_id)
        REFERENCES participacao (corrida_id, piloto_id) ON DELETE CASCADE,
    CONSTRAINT fk_volta_composto FOREIGN KEY (composto_id) REFERENCES composto_pneu (id),
    CONSTRAINT uq_volta_numero UNIQUE (corrida_id, piloto_id, numero),
    CONSTRAINT ck_volta_numero CHECK (numero > 0),
    CONSTRAINT ck_volta_setores CHECK (setor1_ms > 0 AND setor2_ms > 0 AND setor3_ms > 0),
    CONSTRAINT ck_volta_idade CHECK (idade_pneu >= 0)
);

-- ---------------------------------------------------------------
-- Usuários da API (autenticação JWT)
-- ---------------------------------------------------------------
CREATE TABLE usuario (
    id          bigint GENERATED ALWAYS AS IDENTITY,
    nome        varchar(80)  NOT NULL,
    email       varchar(120) NOT NULL,
    senha_hash  varchar(100) NOT NULL,
    perfil      varchar(12)  NOT NULL DEFAULT 'ENGENHEIRO',
    criado_em   timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT pk_usuario PRIMARY KEY (id),
    CONSTRAINT uq_usuario_email UNIQUE (email),
    CONSTRAINT ck_usuario_perfil CHECK (perfil IN ('ADMIN', 'ENGENHEIRO'))
);

-- ---------------------------------------------------------------
-- View: tempo total calculado a partir dos setores (respeita a 3FN)
-- ---------------------------------------------------------------
CREATE VIEW vw_volta AS
SELECT v.*,
       v.setor1_ms + v.setor2_ms + v.setor3_ms AS tempo_volta_ms
FROM volta v;

COMMIT;
