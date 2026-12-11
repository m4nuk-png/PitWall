// Rotas de engenharia de pista ligadas a uma corrida:
// participações (grid), telemetria por volta, estoque de pneus, pit stops e análise de ritmo.
const { Router } = require('express');
const { z } = require('zod');
const { pool, transacao } = require('../../db/pool');
const AppError = require('../../errors/AppError');
const validar = require('../../middlewares/validar');
const { autenticar, autorizar } = require('../../middlewares/autenticacao');
const { paginacaoSchema, montarPagina } = require('../../utils/paginacao');

const router = Router();
router.use(autenticar);

const id = z.coerce.number().int().positive({ message: 'O id deve ser um inteiro positivo' });
const corridaParam = z.object({ id });
const inteiroPositivo = z.number().int().positive();

async function exigirCorrida(cliente, corridaId) {
  const { rows } = await cliente.query('SELECT id, status, total_voltas FROM corrida WHERE id = $1', [corridaId]);
  if (!rows[0]) throw AppError.naoEncontrado(`Corrida ${corridaId} não encontrada`);
  return rows[0];
}

async function exigirParticipacao(cliente, corridaId, pilotoId) {
  const { rowCount } = await cliente.query(
    'SELECT 1 FROM participacao WHERE corrida_id = $1 AND piloto_id = $2', [corridaId, pilotoId],
  );
  if (!rowCount) throw AppError.naoEncontrado(`Piloto ${pilotoId} não participa da corrida ${corridaId}`);
}

// ---------------------------------------------------------------
// Participações (grid de largada e resultado)
// ---------------------------------------------------------------
router.get('/:id/participacoes', validar(corridaParam, 'params'), async (req, res) => {
  const corridaId = req.validado.params.id;
  await exigirCorrida(pool, corridaId);
  const { rows } = await pool.query(
    `SELECT pa.piloto_id AS "pilotoId", p.sigla, p.nome, e.nome AS equipe,
            pa.posicao_largada AS "posicaoLargada", pa.posicao_final AS "posicaoFinal",
            pa.status_final AS "statusFinal"
     FROM participacao pa
     JOIN piloto p ON p.id = pa.piloto_id
     JOIN equipe e ON e.id = p.equipe_id
     WHERE pa.corrida_id = $1
     ORDER BY pa.posicao_final NULLS LAST, pa.posicao_largada`,
    [corridaId],
  );
  res.json(rows);
});

const participacaoSchema = z.object({
  pilotoId: inteiroPositivo,
  posicaoLargada: inteiroPositivo,
  pneus: z.array(z.object({ compostoId: inteiroPositivo, jogos: z.number().int().min(0).max(20) })).optional(),
});

// Inscreve um piloto na corrida e cria o estoque de pneus dele na MESMA transação.
router.post('/:id/participacoes', autorizar('ADMIN'), validar(corridaParam, 'params'),
  validar(participacaoSchema), async (req, res) => {
    const corridaId = req.validado.params.id;
    const { pilotoId, posicaoLargada, pneus } = req.validado.body;

    const criada = await transacao(async (cliente) => {
      await exigirCorrida(cliente, corridaId);
      await cliente.query(
        'INSERT INTO participacao (corrida_id, piloto_id, posicao_largada) VALUES ($1, $2, $3)',
        [corridaId, pilotoId, posicaoLargada],
      );
      if (pneus?.length) {
        for (const p of pneus) {
          await cliente.query(
            'INSERT INTO estoque_pneu (corrida_id, piloto_id, composto_id, jogos_disponiveis) VALUES ($1, $2, $3, $4)',
            [corridaId, pilotoId, p.compostoId, p.jogos],
          );
        }
      } else {
        // Padrão: 2 jogos de cada composto, 1 de chuva extrema.
        await cliente.query(
          `INSERT INTO estoque_pneu (corrida_id, piloto_id, composto_id, jogos_disponiveis)
           SELECT $1, $2, id, CASE nome WHEN 'WET' THEN 1 ELSE 2 END FROM composto_pneu`,
          [corridaId, pilotoId],
        );
      }
      return { corridaId, pilotoId, posicaoLargada };
    });
    res.status(201).json(criada);
  });

// ---------------------------------------------------------------
// Telemetria por volta
// ---------------------------------------------------------------
const voltasQuery = z.object({
  ...paginacaoSchema,
  tamanho: z.coerce.number().int().min(1).max(100).default(20),
  pilotoId: id.optional(),
  compostoId: id.optional(),
  pitStop: z.enum(['true', 'false']).transform((v) => v === 'true').optional(),
});

router.get('/:id/voltas', validar(corridaParam, 'params'), validar(voltasQuery, 'query'), async (req, res) => {
  const corridaId = req.validado.params.id;
  const q = req.validado.query;
  await exigirCorrida(pool, corridaId);

  const valores = [corridaId];
  const condicoes = ['v.corrida_id = $1'];
  if (q.pilotoId) { valores.push(q.pilotoId); condicoes.push(`v.piloto_id = $${valores.length}`); }
  if (q.compostoId) { valores.push(q.compostoId); condicoes.push(`v.composto_id = $${valores.length}`); }
  if (q.pitStop !== undefined) { valores.push(q.pitStop); condicoes.push(`v.pit_stop = $${valores.length}`); }
  const where = condicoes.join(' AND ');

  const total = await pool.query(`SELECT count(*)::int AS total FROM volta v WHERE ${where}`, valores);
  const { rows } = await pool.query(
    `SELECT v.id, v.piloto_id AS "pilotoId", p.sigla, v.numero,
            v.setor1_ms AS "setor1Ms", v.setor2_ms AS "setor2Ms", v.setor3_ms AS "setor3Ms",
            v.tempo_volta_ms AS "tempoVoltaMs", c.nome AS composto,
            v.idade_pneu AS "idadePneu", v.pit_stop AS "pitStop"
     FROM vw_volta v
     JOIN piloto p ON p.id = v.piloto_id
     JOIN composto_pneu c ON c.id = v.composto_id
     WHERE ${where}
     ORDER BY v.numero ${q.direcao}, p.sigla
     LIMIT $${valores.length + 1} OFFSET $${valores.length + 2}`,
    [...valores, q.tamanho, (q.pagina - 1) * q.tamanho],
  );
  res.json(montarPagina(rows, total.rows[0].total, q));
});

const voltaSchema = z.object({
  pilotoId: inteiroPositivo,
  numero: inteiroPositivo,
  setor1Ms: inteiroPositivo,
  setor2Ms: inteiroPositivo,
  setor3Ms: inteiroPositivo,
  compostoId: inteiroPositivo,
  idadePneu: z.number().int().min(0).default(0),
});

// Registra a telemetria de uma volta (ADMIN ou ENGENHEIRO).
router.post('/:id/voltas', autorizar('ADMIN', 'ENGENHEIRO'), validar(corridaParam, 'params'),
  validar(voltaSchema), async (req, res) => {
    const corridaId = req.validado.params.id;
    const v = req.validado.body;
    const corrida = await exigirCorrida(pool, corridaId);
    if (corrida.status !== 'EM_ANDAMENTO') {
      throw AppError.conflito('Só é possível registrar voltas em corridas EM_ANDAMENTO');
    }
    if (v.numero > corrida.total_voltas) {
      throw AppError.requisicaoInvalida(`A corrida tem apenas ${corrida.total_voltas} voltas`);
    }
    await exigirParticipacao(pool, corridaId, v.pilotoId);
    const { rows } = await pool.query(
      `INSERT INTO volta (corrida_id, piloto_id, numero, setor1_ms, setor2_ms, setor3_ms, composto_id, idade_pneu)
       VALUES ($1, $2, $3, $4, $5, $6, $7, $8)
       RETURNING id, piloto_id AS "pilotoId", numero, setor1_ms AS "setor1Ms", setor2_ms AS "setor2Ms",
                 setor3_ms AS "setor3Ms", setor1_ms + setor2_ms + setor3_ms AS "tempoVoltaMs",
                 composto_id AS "compostoId", idade_pneu AS "idadePneu", pit_stop AS "pitStop"`,
      [corridaId, v.pilotoId, v.numero, v.setor1Ms, v.setor2Ms, v.setor3Ms, v.compostoId, v.idadePneu],
    );
    res.status(201).json(rows[0]);
  });

// ---------------------------------------------------------------
// Estoque de pneus e pit stop (operação transacional)
// ---------------------------------------------------------------
router.get('/:id/pneus', validar(corridaParam, 'params'),
  validar(z.object({ pilotoId: id.optional() }), 'query'), async (req, res) => {
    const corridaId = req.validado.params.id;
    const { pilotoId } = req.validado.query;
    await exigirCorrida(pool, corridaId);
    const { rows } = await pool.query(
      `SELECT e.piloto_id AS "pilotoId", p.sigla, c.id AS "compostoId", c.nome AS composto,
              c.cor, e.jogos_disponiveis AS "jogosDisponiveis"
       FROM estoque_pneu e
       JOIN piloto p ON p.id = e.piloto_id
       JOIN composto_pneu c ON c.id = e.composto_id
       WHERE e.corrida_id = $1 AND ($2::bigint IS NULL OR e.piloto_id = $2)
       ORDER BY p.sigla, c.id`,
      [corridaId, pilotoId ?? null],
    );
    res.json(rows);
  });

const pitStopSchema = z.object({
  pilotoId: inteiroPositivo,
  volta: inteiroPositivo,
  compostoId: inteiroPositivo,
});

// PIT STOP: dá baixa em 1 jogo do composto escolhido e marca a volta como parada.
// As duas alterações acontecem em uma única transação: se não houver pneu,
// nada é gravado (ROLLBACK) e a API responde 409.
router.post('/:id/pit-stops', autorizar('ADMIN', 'ENGENHEIRO'), validar(corridaParam, 'params'),
  validar(pitStopSchema), async (req, res) => {
    const corridaId = req.validado.params.id;
    const { pilotoId, volta, compostoId } = req.validado.body;

    const resultado = await transacao(async (cliente) => {
      await exigirCorrida(cliente, corridaId);
      await exigirParticipacao(cliente, corridaId, pilotoId);

      const voltaAtual = await cliente.query(
        'SELECT id, pit_stop FROM volta WHERE corrida_id = $1 AND piloto_id = $2 AND numero = $3 FOR UPDATE',
        [corridaId, pilotoId, volta],
      );
      if (!voltaAtual.rows[0]) throw AppError.naoEncontrado(`Volta ${volta} do piloto ${pilotoId} ainda não foi registrada`);
      if (voltaAtual.rows[0].pit_stop) throw AppError.conflito(`A volta ${volta} já tem um pit stop registrado`);

      // FOR UPDATE trava a linha do estoque: dois pit stops simultâneos não usam o mesmo jogo.
      const estoque = await cliente.query(
        `SELECT e.jogos_disponiveis, c.nome FROM estoque_pneu e JOIN composto_pneu c ON c.id = e.composto_id
         WHERE e.corrida_id = $1 AND e.piloto_id = $2 AND e.composto_id = $3 FOR UPDATE OF e`,
        [corridaId, pilotoId, compostoId],
      );
      if (!estoque.rows[0]) throw AppError.naoEncontrado(`Composto ${compostoId} não está no estoque do piloto`);
      if (estoque.rows[0].jogos_disponiveis === 0) {
        throw AppError.conflito(`Sem jogos de ${estoque.rows[0].nome} disponíveis para o piloto ${pilotoId}`);
      }

      await cliente.query('UPDATE volta SET pit_stop = true WHERE id = $1', [voltaAtual.rows[0].id]);
      const atualizado = await cliente.query(
        `UPDATE estoque_pneu SET jogos_disponiveis = jogos_disponiveis - 1
         WHERE corrida_id = $1 AND piloto_id = $2 AND composto_id = $3
         RETURNING jogos_disponiveis`,
        [corridaId, pilotoId, compostoId],
      );
      return {
        corridaId, pilotoId, volta,
        compostoMontado: estoque.rows[0].nome,
        jogosRestantes: atualizado.rows[0].jogos_disponiveis,
      };
    });
    res.status(201).json(resultado);
  });

// ---------------------------------------------------------------
// Análise de performance da corrida
// ---------------------------------------------------------------
// Considera "voltas representativas": exclui a volta 1 (largada) e as voltas de pit stop.
router.get('/:id/analise', validar(corridaParam, 'params'), async (req, res) => {
  const corridaId = req.validado.params.id;
  await exigirCorrida(pool, corridaId);

  const { rows: pilotos } = await pool.query(
    `WITH representativas AS (
         SELECT * FROM vw_volta WHERE corrida_id = $1 AND numero > 1 AND NOT pit_stop
     ),
     melhor AS (
         SELECT DISTINCT ON (piloto_id) piloto_id, numero, tempo_volta_ms
         FROM representativas ORDER BY piloto_id, tempo_volta_ms, numero
     )
     SELECT p.id AS "pilotoId", p.sigla, p.nome, e.nome AS equipe,
            count(*)::int AS "voltasRepresentativas",
            m.tempo_volta_ms AS "melhorVoltaMs", m.numero AS "melhorVoltaNumero",
            round(avg(r.tempo_volta_ms))::int AS "ritmoMedioMs",
            round(stddev_samp(r.tempo_volta_ms))::int AS "consistenciaDesvioMs",
            min(r.setor1_ms) AS "melhorSetor1Ms", min(r.setor2_ms) AS "melhorSetor2Ms",
            min(r.setor3_ms) AS "melhorSetor3Ms",
            (min(r.setor1_ms) + min(r.setor2_ms) + min(r.setor3_ms))::int AS "voltaIdealMs"
     FROM representativas r
     JOIN melhor m ON m.piloto_id = r.piloto_id
     JOIN piloto p ON p.id = r.piloto_id
     JOIN equipe e ON e.id = p.equipe_id
     GROUP BY p.id, p.sigla, p.nome, e.nome, m.tempo_volta_ms, m.numero
     ORDER BY m.tempo_volta_ms`,
    [corridaId],
  );

  // Degradação: inclinação da reta tempo x idade do pneu (ms perdidos por volta de uso).
  const { rows: stints } = await pool.query(
    `SELECT v.piloto_id AS "pilotoId", c.nome AS composto, count(*)::int AS voltas,
            round(avg(v.tempo_volta_ms))::int AS "ritmoMedioMs",
            round(regr_slope(v.tempo_volta_ms, v.idade_pneu)::numeric, 1) AS "degradacaoMsPorVolta"
     FROM vw_volta v
     JOIN composto_pneu c ON c.id = v.composto_id
     WHERE v.corrida_id = $1 AND v.numero > 1 AND NOT v.pit_stop
     GROUP BY v.piloto_id, c.id, c.nome
     ORDER BY v.piloto_id, c.id`,
    [corridaId],
  );

  const melhorGeral = pilotos[0]?.melhorVoltaMs;
  const melhorSetor = (n) => Math.min(...pilotos.map((p) => p[`melhorSetor${n}Ms`]));
  res.json({
    corridaId,
    criterio: 'Voltas representativas: exclui a volta 1 e as voltas com pit stop',
    voltaMaisRapida: pilotos[0]
      ? { pilotoId: pilotos[0].pilotoId, sigla: pilotos[0].sigla, tempoMs: melhorGeral, volta: pilotos[0].melhorVoltaNumero }
      : null,
    voltaIdealDaCorridaMs: pilotos.length ? melhorSetor(1) + melhorSetor(2) + melhorSetor(3) : null,
    pilotos: pilotos.map((p) => ({
      ...p,
      gapParaMelhorMs: p.melhorVoltaMs - melhorGeral,
      tempoPerdidoVsIdealMs: p.melhorVoltaMs - p.voltaIdealMs,
      ritmoPorComposto: stints.filter((s) => s.pilotoId === p.pilotoId).map(({ pilotoId, ...s }) => s),
    })),
  });
});

module.exports = router;
