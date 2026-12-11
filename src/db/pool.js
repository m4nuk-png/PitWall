const { Pool } = require('pg');
const env = require('../config/env');

// Pool de conexões com o PostgreSQL. Os tipos bigint e numeric chegam como
// string no driver "pg"; convertemos para number porque os valores do
// projeto cabem com folga em um Number do JavaScript.
const { types } = require('pg');
types.setTypeParser(20, (v) => Number(v)); // int8 / bigint
types.setTypeParser(1700, (v) => Number(v)); // numeric
types.setTypeParser(1082, (v) => v); // date -> 'AAAA-MM-DD' (sem fuso horário)

const pool = new Pool({
  connectionString: env.databaseUrl,
  ssl: env.databaseSsl ? { rejectUnauthorized: false } : undefined,
  max: 10,
});

/** Executa uma função dentro de uma transação (BEGIN / COMMIT / ROLLBACK). */
async function transacao(fn) {
  const cliente = await pool.connect();
  try {
    await cliente.query('BEGIN');
    const resultado = await fn(cliente);
    await cliente.query('COMMIT');
    return resultado;
  } catch (erro) {
    await cliente.query('ROLLBACK');
    throw erro;
  } finally {
    cliente.release();
  }
}

module.exports = { pool, transacao };
