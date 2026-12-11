// Prepara um banco VAZIO (ex.: PostgreSQL do Render) com os scripts 01, 02 e 03.
// Se a tabela "equipe" já existir, não faz nada. Uso: npm run db:setup
// Os scripts 04 (usuários do SGBD) e 05 (demonstração de transações) usam
// comandos do psql e devem ser executados com o psql.
const fs = require('node:fs');
const path = require('node:path');
const { pool } = require('../src/db/pool');

async function main() {
  const { rows } = await pool.query("SELECT to_regclass('public.equipe') AS existe");
  if (rows[0].existe) {
    console.log('Banco já configurado: nada a fazer.');
    return;
  }
  for (const arquivo of ['01_ddl.sql', '02_dml.sql', '03_indices.sql']) {
    const sql = fs.readFileSync(path.join(__dirname, '..', 'database', arquivo), 'utf8');
    await pool.query(sql);
    console.log(`Executado: database/${arquivo}`);
  }
}

main()
  .catch((e) => { console.error(e); process.exitCode = 1; })
  .finally(() => pool.end());
