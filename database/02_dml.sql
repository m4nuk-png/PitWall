-- =====================================================================
-- PitWall · 02_dml.sql
-- Dados de teste (fictícios para equipes e pilotos; circuitos reais).
-- Escopo da análise: 2 corridas com 5 equipes e 2 pilotos por equipe.
--   Corrida 1 · GP de São Paulo (FINALIZADA, telemetria completa)
--   Corrida 2 · GP da Itália    (EM_ANDAMENTO, até a volta 20)
-- As corridas 3 a 5 ficam AGENDADAS no calendário, sem telemetria,
-- para que todas as tabelas principais tenham pelo menos 5 registros.
-- Execute depois do 01_ddl.sql em um banco recém-criado.
-- =====================================================================
BEGIN;

INSERT INTO equipe (nome, pais_sede, chefe_equipe, unidade_potencia) VALUES
    ('Delta Racing',      'Brasil',        'Helena Duarte',   'Aurora V6'),
    ('Apex Motorsport',   'Reino Unido',   'Oliver Grant',    'Titan Hybrid'),
    ('Vortex GP',         'Itália',        'Marco Bellini',   'Aurora V6'),
    ('Kinetic F1 Team',   'Alemanha',      'Lena Hoffmann',   'Kraft E-Turbo'),
    ('Ignis Racing',      'Japão',         'Kenji Sato',      'Titan Hybrid');

INSERT INTO piloto (equipe_id, nome, sigla, numero, nacionalidade, data_nascimento) VALUES
    (1, 'Ana Lima',          'LIM', 12, 'Brasil',       '2001-03-14'),
    (1, 'Rafael Costa',      'COS', 27, 'Brasil',       '1999-08-02'),
    (2, 'James Whitmore',    'WHI',  7, 'Reino Unido',  '1998-11-21'),
    (2, 'Sofia Navarro',     'NAV', 19, 'Espanha',      '2002-05-30'),
    (3, 'Luca Ferraro',      'FER', 16, 'Itália',       '2000-01-09'),
    (3, 'Mateo Rojas',       'ROJ', 33, 'Argentina',    '2003-07-17'),
    (4, 'Max Keller',        'KEL',  5, 'Alemanha',     '1997-04-25'),
    (4, 'Elise Martin',      'MAR', 44, 'França',       '2001-12-03'),
    (5, 'Haruto Tanaka',     'TAN', 22, 'Japão',        '2000-09-11'),
    (5, 'Noah Bennett',      'BEN', 81, 'Austrália',    '1999-02-18');

INSERT INTO circuito (nome, pais, cidade, extensao_m, numero_curvas) VALUES
    ('Autódromo José Carlos Pace', 'Brasil',      'São Paulo',   4309, 15),
    ('Autodromo Nazionale Monza',  'Itália',      'Monza',       5793, 11),
    ('Silverstone Circuit',        'Reino Unido', 'Silverstone', 5891, 18),
    ('Circuit de Spa-Francorchamps','Bélgica',    'Stavelot',    7004, 19),
    ('Suzuka International Racing Course', 'Japão', 'Suzuka',    5807, 18);

INSERT INTO composto_pneu (nome, cor, tipo) VALUES
    ('SOFT',         'Vermelho', 'SLICK'),
    ('MEDIUM',       'Amarelo',  'SLICK'),
    ('HARD',         'Branco',   'SLICK'),
    ('INTERMEDIATE', 'Verde',    'CHUVA'),
    ('WET',          'Azul',     'CHUVA');

INSERT INTO corrida (circuito_id, nome, temporada, rodada, data_corrida, total_voltas, status) VALUES
    (1, 'GP de São Paulo PitWall',    2026, 1, '2026-03-08', 71, 'FINALIZADA'),
    (2, 'GP da Itália PitWall',       2026, 2, '2026-04-05', 53, 'EM_ANDAMENTO'),
    (3, 'GP da Grã-Bretanha PitWall', 2026, 3, '2026-05-10', 52, 'AGENDADA'),
    (4, 'GP da Bélgica PitWall',      2026, 4, '2026-06-14', 44, 'AGENDADA'),
    (5, 'GP do Japão PitWall',        2026, 5, '2026-07-12', 53, 'AGENDADA');

-- N:N corrida x piloto: as 2 corridas analisadas com o grid completo (10 pilotos).
INSERT INTO participacao (corrida_id, piloto_id, posicao_largada)
SELECT c.id, p.id, row_number() OVER (PARTITION BY c.id ORDER BY (p.id * 7 + c.id * 3) % 11, p.id)
FROM corrida c
CROSS JOIN piloto p
WHERE c.id IN (1, 2);

-- Estoque inicial de pneus: 2 jogos de cada slick, 2 intermediários e 1 de chuva.
INSERT INTO estoque_pneu (corrida_id, piloto_id, composto_id, jogos_disponiveis)
SELECT pa.corrida_id, pa.piloto_id, cp.id,
       CASE cp.nome WHEN 'WET' THEN 1 ELSE 2 END
FROM participacao pa
CROSS JOIN composto_pneu cp;

-- ---------------------------------------------------------------
-- Telemetria sintética (modelo simples de engenharia de pista):
--   tempo = base do circuito + ritmo do piloto + efeito do composto
--           + degradação * idade do pneu - ganho por consumo de combustível
-- Estratégia de uma parada: pilotos ímpares largam de SOFT, pares de MEDIUM,
-- e todos terminam com HARD. A volta de entrada nos boxes recebe +19 s.
-- Corrida 1 completa (um abandono na volta 38); corrida 2 até a volta 20.
-- ---------------------------------------------------------------
WITH base AS (
    SELECT pa.corrida_id, pa.piloto_id, c.total_voltas,
           CASE pa.corrida_id WHEN 1 THEN 71500 ELSE 81200 END AS base_ms,
           ((pa.piloto_id * 97) % 10) * 110 AS ritmo_ms,
           CASE WHEN pa.piloto_id % 2 = 1 THEN 1 ELSE 2 END AS composto_inicial,
           CASE WHEN pa.piloto_id % 2 = 1 THEN 18 + (pa.piloto_id % 5) * 2
                ELSE 27 + (pa.piloto_id % 4) * 2 END AS volta_pit,
           CASE pa.corrida_id WHEN 2 THEN 20
                ELSE CASE WHEN pa.corrida_id = 1 AND pa.piloto_id = 10 THEN 38 ELSE c.total_voltas END
           END AS ultima_volta
    FROM participacao pa
    JOIN corrida c ON c.id = pa.corrida_id
    WHERE pa.corrida_id IN (1, 2)
),
voltas AS (
    SELECT b.*, n,
           CASE WHEN n <= b.volta_pit THEN b.composto_inicial ELSE 3 END AS composto_id,
           CASE WHEN n <= b.volta_pit THEN n ELSE n - b.volta_pit END AS idade
    FROM base b
    CROSS JOIN LATERAL generate_series(1, b.ultima_volta) AS n
),
tempos AS (
    SELECT v.*,
           v.base_ms + v.ritmo_ms
           + CASE v.composto_id WHEN 1 THEN -650 WHEN 2 THEN -250 ELSE 0 END
           + v.idade * CASE v.composto_id WHEN 1 THEN 85 WHEN 2 THEN 55 ELSE 40 END
           - v.n * 30
           + ((v.piloto_id * 37 + v.n * 13) % 17) * 18 AS tempo_ms,
           (((v.piloto_id * 31 + v.n * 7) % 11) - 5) * 25 AS s1_var,
           (((v.piloto_id * 17 + v.n * 5) % 13) - 6) * 20 AS s2_var
    FROM voltas v
)
INSERT INTO volta (corrida_id, piloto_id, numero, setor1_ms, setor2_ms, setor3_ms,
                   composto_id, idade_pneu, pit_stop)
SELECT corrida_id, piloto_id, n,
       -- Cada setor recebe uma variação própria; o setor 3 fecha a soma.
       round(tempo_ms * 0.27)::int + s1_var,
       round(tempo_ms * 0.46)::int + s2_var,
       (tempo_ms - round(tempo_ms * 0.27) - round(tempo_ms * 0.46))::int - s1_var - s2_var
           + CASE WHEN n = volta_pit THEN 19000 ELSE 0 END,
       composto_id, idade, n = volta_pit
FROM tempos
ORDER BY corrida_id, piloto_id, n;

-- Baixa no estoque: cada parada consumiu um jogo de HARD.
UPDATE estoque_pneu e
SET jogos_disponiveis = e.jogos_disponiveis - 1
FROM (SELECT DISTINCT corrida_id, piloto_id FROM volta WHERE pit_stop) p
WHERE e.corrida_id = p.corrida_id AND e.piloto_id = p.piloto_id AND e.composto_id = 3;

-- Cenário para o teste de transação: Ana Lima (piloto 1) já parou na volta 20
-- da corrida 2 e ficou sem jogos de HARD (o outro jogo foi descartado por dano).
UPDATE estoque_pneu SET jogos_disponiveis = 0
WHERE corrida_id = 2 AND piloto_id = 1 AND composto_id = 3;

-- Resultado oficial das corridas com telemetria finalizada.
UPDATE participacao pa
SET posicao_final = r.posicao,
    status_final  = CASE WHEN r.voltas < r.total_voltas THEN 'DNF' ELSE 'CLASSIFICADO' END
FROM (
    SELECT v.corrida_id, v.piloto_id, c.total_voltas, count(*) AS voltas,
           row_number() OVER (PARTITION BY v.corrida_id
                              ORDER BY count(*) DESC, sum(v.tempo_volta_ms)) AS posicao
    FROM vw_volta v
    JOIN corrida c ON c.id = v.corrida_id
    WHERE c.status = 'FINALIZADA'
    GROUP BY v.corrida_id, v.piloto_id, c.total_voltas
) r
WHERE pa.corrida_id = r.corrida_id AND pa.piloto_id = r.piloto_id;

COMMIT;

-- Conferência rápida
SELECT 'equipe' AS tabela, count(*) FROM equipe
UNION ALL SELECT 'piloto', count(*) FROM piloto
UNION ALL SELECT 'circuito', count(*) FROM circuito
UNION ALL SELECT 'composto_pneu', count(*) FROM composto_pneu
UNION ALL SELECT 'corrida', count(*) FROM corrida
UNION ALL SELECT 'participacao', count(*) FROM participacao
UNION ALL SELECT 'estoque_pneu', count(*) FROM estoque_pneu
UNION ALL SELECT 'volta', count(*) FROM volta;
