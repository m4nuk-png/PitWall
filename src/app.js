require('./config/zod');
const path = require('node:path');
const fs = require('node:fs');
const express = require('express');
const helmet = require('helmet');
const cors = require('cors');
const swaggerUi = require('swagger-ui-express');
const YAML = require('yaml');

const { pool } = require('./db/pool');
const { authRouter } = require('./modules/auth/auth.routes');
const { equipes, pilotos, circuitos, corridas } = require('./modules/cadastros');
const engenhariaRouter = require('./modules/corridas/engenharia.routes');
const { autenticar } = require('./middlewares/autenticacao');
const { errorHandler, rotaNaoEncontrada } = require('./middlewares/errorHandler');

const app = express();
const openapi = YAML.parse(fs.readFileSync(path.join(__dirname, 'docs', 'openapi.yaml'), 'utf8'));

app.set('trust proxy', 1);
app.use(helmet({ contentSecurityPolicy: false })); // CSP desligada para o Swagger UI carregar
app.use(cors());
app.use(express.json({ limit: '100kb' }));

// Documentação
app.get('/', (_req, res) => res.redirect('/docs'));
app.get('/openapi.json', (_req, res) => res.json(openapi));
app.use('/docs', swaggerUi.serve, swaggerUi.setup(openapi, {
  customSiteTitle: 'PitWall API · Swagger',
  swaggerOptions: { persistAuthorization: true },
}));

// Saúde (usada pelo Render e para "acordar" o banco antes da apresentação)
app.get('/health', async (_req, res) => {
  try {
    await pool.query('SELECT 1');
    res.json({ status: 'UP', banco: 'UP', horario: new Date().toISOString() });
  } catch {
    res.status(503).json({ status: 'DOWN', banco: 'DOWN', horario: new Date().toISOString() });
  }
});

// API
app.use('/api/auth', authRouter);
app.use('/api/equipes', equipes);
app.use('/api/pilotos', pilotos);
app.use('/api/circuitos', circuitos);
app.use('/api/corridas', corridas);
app.use('/api/corridas', engenhariaRouter);
app.get('/api/compostos', autenticar, async (_req, res) => {
  const { rows } = await pool.query('SELECT id, nome, cor, tipo FROM composto_pneu ORDER BY id');
  res.json(rows);
});

app.use(rotaNaoEncontrada);
app.use(errorHandler);

module.exports = app;
