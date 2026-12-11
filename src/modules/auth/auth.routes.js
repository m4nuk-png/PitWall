const { Router } = require('express');
const { z } = require('zod');
const bcrypt = require('bcryptjs');
const jwt = require('jsonwebtoken');
const env = require('../../config/env');
const { pool } = require('../../db/pool');
const AppError = require('../../errors/AppError');
const validar = require('../../middlewares/validar');
const { autenticar } = require('../../middlewares/autenticacao');

const router = Router();

const cadastroSchema = z.object({
  nome: z.string().trim().min(2).max(80),
  email: z.email('E-mail inválido').max(120).transform((e) => e.toLowerCase()),
  senha: z.string().min(8, 'A senha deve ter pelo menos 8 caracteres').max(72),
});

const loginSchema = z.object({
  email: z.email('E-mail inválido').transform((e) => e.toLowerCase()),
  senha: z.string().min(1, 'Informe a senha'),
});

const camposPublicos = 'id, nome, email, perfil, criado_em AS "criadoEm"';

// Cadastro público: sempre cria um usuário ENGENHEIRO.
// Usuários ADMIN são criados apenas pela variável ADMIN_EMAIL/ADMIN_PASSWORD.
router.post('/cadastro', validar(cadastroSchema), async (req, res) => {
  const { nome, email, senha } = req.validado.body;
  const senhaHash = await bcrypt.hash(senha, 10);
  try {
    const { rows } = await pool.query(
      `INSERT INTO usuario (nome, email, senha_hash, perfil) VALUES ($1, $2, $3, 'ENGENHEIRO')
       RETURNING ${camposPublicos}`,
      [nome, email, senhaHash],
    );
    res.status(201).json(rows[0]);
  } catch (e) {
    if (e.code === '23505') throw AppError.conflito('Já existe um usuário com este e-mail');
    throw e;
  }
});

router.post('/login', validar(loginSchema), async (req, res) => {
  const { email, senha } = req.validado.body;
  const { rows } = await pool.query('SELECT id, nome, email, perfil, senha_hash FROM usuario WHERE email = $1', [email]);
  const usuario = rows[0];
  // Mesma mensagem para e-mail inexistente e senha errada (não revela quais e-mails existem).
  if (!usuario || !(await bcrypt.compare(senha, usuario.senha_hash))) {
    throw AppError.naoAutenticado('E-mail ou senha incorretos');
  }
  const token = jwt.sign({ email: usuario.email, perfil: usuario.perfil }, env.jwtSecret, {
    subject: String(usuario.id),
    expiresIn: env.jwtExpiraEm,
  });
  res.json({
    token,
    tipo: 'Bearer',
    expiraEm: env.jwtExpiraEm,
    usuario: { id: usuario.id, nome: usuario.nome, email: usuario.email, perfil: usuario.perfil },
  });
});

// Rota protegida: devolve o usuário dono do token.
router.get('/me', autenticar, async (req, res) => {
  const { rows } = await pool.query(`SELECT ${camposPublicos} FROM usuario WHERE id = $1`, [req.usuario.id]);
  if (!rows[0]) throw AppError.naoAutenticado('Usuário do token não existe mais');
  res.json(rows[0]);
});

/** Cria o usuário ADMIN inicial a partir das variáveis de ambiente, se ainda não existir. */
async function garantirAdmin() {
  const { nome, email, senha } = env.admin;
  if (!email || !senha) return false;
  const senhaHash = await bcrypt.hash(senha, 10);
  const { rowCount } = await pool.query(
    `INSERT INTO usuario (nome, email, senha_hash, perfil) VALUES ($1, $2, $3, 'ADMIN')
     ON CONFLICT (email) DO NOTHING`,
    [nome, email.toLowerCase(), senhaHash],
  );
  return rowCount > 0;
}

module.exports = { authRouter: router, garantirAdmin };
