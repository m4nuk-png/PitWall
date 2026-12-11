// Centraliza a leitura das variáveis de ambiente.
// Nenhuma credencial fica no código: tudo vem do .env (local) ou do painel da nuvem.
const fs = require('node:fs');
const path = require('node:path');

const arquivoEnv = path.join(__dirname, '..', '..', '.env');
require('dotenv').config({ path: arquivoEnv, quiet: true });

function obrigatoria(nome) {
  const valor = process.env[nome];
  if (!valor) {
    const dica = fs.existsSync(arquivoEnv)
      ? `Preencha ${nome} no arquivo .env.`
      : 'O arquivo .env não existe. Crie com "cp .env.example .env" na raiz do projeto e ajuste os valores.';
    throw new Error(`Variável de ambiente ${nome} não definida. ${dica}`);
  }
  return valor;
}

const jwtSecret = obrigatoria('JWT_SECRET');
if (jwtSecret.length < 32) {
  throw new Error('JWT_SECRET precisa ter pelo menos 32 caracteres.');
}

module.exports = {
  porta: Number(process.env.PORT) || 3000,
  ambiente: process.env.NODE_ENV || 'development',
  databaseUrl: obrigatoria('DATABASE_URL'),
  databaseSsl: process.env.DATABASE_SSL === 'true',
  jwtSecret,
  jwtExpiraEm: process.env.JWT_EXPIRES_IN || '2h',
  admin: {
    nome: process.env.ADMIN_NAME || 'Administrador PitWall',
    email: process.env.ADMIN_EMAIL,
    senha: process.env.ADMIN_PASSWORD,
  },
};
