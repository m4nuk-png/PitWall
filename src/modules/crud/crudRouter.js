const { Router } = require('express');
const { z } = require('zod');
const { pool } = require('../../db/pool');
const AppError = require('../../errors/AppError');
const validar = require('../../middlewares/validar');
const { autenticar, autorizar } = require('../../middlewares/autenticacao');
const { paginacaoSchema, montarPagina } = require('../../utils/paginacao');

const idParam = z.object({ id: z.coerce.number().int().positive({ message: 'O id deve ser um inteiro positivo' }) });

/**
 * Gera um CRUD REST completo para uma tabela simples.
 *
 * @param {object} cfg
 * @param {string} cfg.tabela            nome da tabela no banco
 * @param {string} cfg.naoEncontrado     mensagem 404, ex.: (id) => `Equipe ${id} não encontrada`
 * @param {Record<string,string>} cfg.campos  campo da API (camelCase) -> coluna (snake_case)
 * @param {import('zod').ZodObject} cfg.schema  validação do corpo (POST e PUT)
 * @param {Record<string,{coluna:string, op:'eq'|'ilike', tipo:any}>} cfg.filtros
 * @param {string} cfg.ordenacaoPadrao   campo da API usado por padrão na ordenação
 *
 * Regras de acesso: leitura para qualquer usuário autenticado;
 * criação, alteração e exclusão apenas para ADMIN.
 */
function crudRouter(cfg) {
  const router = Router();
  const camposApi = Object.keys(cfg.campos);
  const select = ['id', ...camposApi.map((c) => `${cfg.campos[c]} AS "${c}"`)].join(', ');

  const listarSchema = z.object({
    ...paginacaoSchema,
    ordenarPor: z.enum(['id', ...camposApi]).default(cfg.ordenacaoPadrao || 'id'),
    ...Object.fromEntries(Object.entries(cfg.filtros || {}).map(([k, f]) => [k, f.tipo.optional()])),
  });

  async function buscarPorId(id) {
    const { rows } = await pool.query(`SELECT ${select} FROM ${cfg.tabela} WHERE id = $1`, [id]);
    if (!rows[0]) throw AppError.naoEncontrado(cfg.naoEncontrado(id));
    return rows[0];
  }

  router.use(autenticar);

  // LISTAR com filtros e paginação
  router.get('/', validar(listarSchema, 'query'), async (req, res) => {
    const q = req.validado.query;
    const condicoes = [];
    const valores = [];
    for (const [param, f] of Object.entries(cfg.filtros || {})) {
      if (q[param] === undefined) continue;
      valores.push(f.op === 'ilike' ? `%${q[param]}%` : q[param]);
      condicoes.push(`${f.coluna} ${f.op === 'ilike' ? 'ILIKE' : '='} $${valores.length}`);
    }
    const where = condicoes.length ? `WHERE ${condicoes.join(' AND ')}` : '';
    const ordem = q.ordenarPor === 'id' ? 'id' : cfg.campos[q.ordenarPor];

    const total = await pool.query(`SELECT count(*)::int AS total FROM ${cfg.tabela} ${where}`, valores);
    const { rows } = await pool.query(
      `SELECT ${select} FROM ${cfg.tabela} ${where}
       ORDER BY ${ordem} ${q.direcao}, id
       LIMIT $${valores.length + 1} OFFSET $${valores.length + 2}`,
      [...valores, q.tamanho, (q.pagina - 1) * q.tamanho],
    );
    res.json(montarPagina(rows, total.rows[0].total, q));
  });

  // BUSCAR por id
  router.get('/:id', validar(idParam, 'params'), async (req, res) => {
    res.json(await buscarPorId(req.validado.params.id));
  });

  // CRIAR
  router.post('/', autorizar('ADMIN'), validar(cfg.schema), async (req, res) => {
    const dados = req.validado.body;
    const colunas = camposApi.filter((c) => dados[c] !== undefined);
    const { rows } = await pool.query(
      `INSERT INTO ${cfg.tabela} (${colunas.map((c) => cfg.campos[c]).join(', ')})
       VALUES (${colunas.map((_, i) => `$${i + 1}`).join(', ')})
       RETURNING ${select}`,
      colunas.map((c) => dados[c]),
    );
    res.status(201).location(`${req.baseUrl}/${rows[0].id}`).json(rows[0]);
  });

  // ATUALIZAR (substituição completa)
  router.put('/:id', autorizar('ADMIN'), validar(idParam, 'params'), validar(cfg.schema), async (req, res) => {
    const { id } = req.validado.params;
    const dados = req.validado.body;
    const colunas = camposApi.filter((c) => dados[c] !== undefined);
    const { rows } = await pool.query(
      `UPDATE ${cfg.tabela}
       SET ${colunas.map((c, i) => `${cfg.campos[c]} = $${i + 1}`).join(', ')}
       WHERE id = $${colunas.length + 1}
       RETURNING ${select}`,
      [...colunas.map((c) => dados[c]), id],
    );
    if (!rows[0]) throw AppError.naoEncontrado(cfg.naoEncontrado(id));
    res.json(rows[0]);
  });

  // EXCLUIR
  router.delete('/:id', autorizar('ADMIN'), validar(idParam, 'params'), async (req, res) => {
    const { id } = req.validado.params;
    const { rowCount } = await pool.query(`DELETE FROM ${cfg.tabela} WHERE id = $1`, [id]);
    if (!rowCount) throw AppError.naoEncontrado(cfg.naoEncontrado(id));
    res.status(204).end();
  });

  return router;
}

module.exports = { crudRouter, idParam };
