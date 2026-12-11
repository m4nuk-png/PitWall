// Testes de integração da API contra um PostgreSQL real (o mesmo do .env).
// Pré-requisito: banco criado com database/01_ddl.sql, 02_dml.sql e 03_indices.sql.
// Execução: npm test
const { test, describe, before, after } = require('node:test');
const assert = require('node:assert/strict');
const request = require('supertest');

const app = require('../src/app');
const { pool } = require('../src/db/pool');
const { garantirAdmin } = require('../src/modules/auth/auth.routes');
const env = require('../src/config/env');

const sufixo = Date.now();
const engenheiro = { nome: 'Engenheira Teste', email: `eng.${sufixo}@pitwall.dev`, senha: 'senhaForte123' };
let tokenAdmin;
let tokenEng;

before(async () => {
  assert.ok(env.admin.email && env.admin.senha, 'Defina ADMIN_EMAIL e ADMIN_PASSWORD no .env para rodar os testes');
  await garantirAdmin();
  const r = await request(app).post('/api/auth/login').send({ email: env.admin.email, senha: env.admin.senha });
  tokenAdmin = r.body.token;
});

after(async () => {
  await pool.query('DELETE FROM usuario WHERE email = $1', [engenheiro.email]);
  await pool.end();
});

const comAdmin = (req) => req.set('Authorization', `Bearer ${tokenAdmin}`);
const comEng = (req) => req.set('Authorization', `Bearer ${tokenEng}`);

describe('Autenticação (fluxos de sucesso)', () => {
  test('cadastro cria usuário ENGENHEIRO -> 201', async () => {
    const r = await request(app).post('/api/auth/cadastro').send(engenheiro);
    assert.equal(r.status, 201);
    assert.equal(r.body.perfil, 'ENGENHEIRO');
    assert.equal(r.body.senha_hash, undefined);
  });

  test('login devolve token JWT -> 200', async () => {
    const r = await request(app).post('/api/auth/login').send({ email: engenheiro.email, senha: engenheiro.senha });
    assert.equal(r.status, 200);
    assert.equal(r.body.tipo, 'Bearer');
    assert.match(r.body.token, /^[\w-]+\.[\w-]+\.[\w-]+$/);
    tokenEng = r.body.token;
  });

  test('rota protegida com token -> 200', async () => {
    const r = await comEng(request(app).get('/api/auth/me'));
    assert.equal(r.status, 200);
    assert.equal(r.body.email, engenheiro.email);
  });
});

describe('Erros esperados (formato padronizado)', () => {
  const formatoPadrao = (body, status) => {
    assert.equal(body.status, status);
    for (const campo of ['erro', 'mensagem', 'caminho', 'timestamp']) assert.ok(body[campo], `faltou ${campo}`);
  };

  test('sem token -> 401', async () => {
    const r = await request(app).get('/api/equipes');
    assert.equal(r.status, 401);
    formatoPadrao(r.body, 401);
  });

  test('token adulterado -> 401', async () => {
    const r = await request(app).get('/api/equipes').set('Authorization', 'Bearer abc.def.ghi');
    assert.equal(r.status, 401);
  });

  test('perfil errado (ENGENHEIRO excluindo equipe) -> 403', async () => {
    const r = await comEng(request(app).delete('/api/equipes/1'));
    assert.equal(r.status, 403);
    formatoPadrao(r.body, 403);
  });

  test('dados inválidos -> 400 com lista de campos', async () => {
    const r = await comAdmin(request(app).post('/api/pilotos')).send({ nome: 'X', sigla: 'abc', numero: 150 });
    assert.equal(r.status, 400);
    formatoPadrao(r.body, 400);
    const campos = r.body.detalhes.map((d) => d.campo);
    for (const c of ['equipeId', 'sigla', 'numero', 'nacionalidade', 'dataNascimento']) assert.ok(campos.includes(c), c);
  });

  test('JSON malformado -> 400', async () => {
    const r = await comAdmin(request(app).post('/api/equipes')).set('Content-Type', 'application/json').send('{"nome":');
    assert.equal(r.status, 400);
  });

  test('recurso inexistente -> 404', async () => {
    const r = await comEng(request(app).get('/api/pilotos/999999'));
    assert.equal(r.status, 404);
    assert.equal(r.body.mensagem, 'Piloto 999999 não encontrado');
  });

  test('id inválido na URL -> 400', async () => {
    const r = await comEng(request(app).get('/api/pilotos/abc'));
    assert.equal(r.status, 400);
  });

  test('cadastro com e-mail repetido -> 409', async () => {
    const r = await request(app).post('/api/auth/cadastro').send(engenheiro);
    assert.equal(r.status, 409);
  });

  test('senha errada -> 401', async () => {
    const r = await request(app).post('/api/auth/login').send({ email: engenheiro.email, senha: 'errada123' });
    assert.equal(r.status, 401);
  });
});

describe('CRUD, paginação e filtros', () => {
  test('ciclo completo de equipe (ADMIN)', async () => {
    const nova = { nome: `Equipe Teste ${sufixo}`, paisSede: 'Brasil', chefeEquipe: 'Teste', unidadePotencia: 'Aurora V6' };
    const criada = await comAdmin(request(app).post('/api/equipes')).send(nova);
    assert.equal(criada.status, 201);
    const { id } = criada.body;

    const duplicada = await comAdmin(request(app).post('/api/equipes')).send(nova);
    assert.equal(duplicada.status, 409);

    const lida = await comEng(request(app).get(`/api/equipes/${id}`));
    assert.equal(lida.body.nome, nova.nome);

    const alterada = await comAdmin(request(app).put(`/api/equipes/${id}`)).send({ ...nova, paisSede: 'Portugal' });
    assert.equal(alterada.status, 200);
    assert.equal(alterada.body.paisSede, 'Portugal');

    assert.equal((await comAdmin(request(app).delete(`/api/equipes/${id}`))).status, 204);
    assert.equal((await comAdmin(request(app).get(`/api/equipes/${id}`))).status, 404);
  });

  test('paginação devolve metadados', async () => {
    const r = await comEng(request(app).get('/api/pilotos?pagina=2&tamanho=3&ordenarPor=nome'));
    assert.equal(r.status, 200);
    assert.equal(r.body.pagina, 2);
    assert.equal(r.body.conteudo.length, 3);
    assert.ok(r.body.totalElementos >= 10);
    assert.equal(r.body.totalPaginas, Math.ceil(r.body.totalElementos / 3));
  });

  test('filtros combinados em corridas', async () => {
    const r = await comEng(request(app).get('/api/corridas?temporada=2026&status=FINALIZADA'));
    assert.equal(r.status, 200);
    assert.ok(r.body.conteudo.every((c) => c.status === 'FINALIZADA' && c.temporada === 2026));
  });

  test('FK inexistente -> 400; excluir equipe com pilotos -> 409', async () => {
    const piloto = { equipeId: 999999, nome: 'Órfão', sigla: 'ORF', numero: 98, nacionalidade: 'Brasil', dataNascimento: '2004-01-01' };
    assert.equal((await comAdmin(request(app).post('/api/pilotos')).send(piloto)).status, 400);
    assert.equal((await comAdmin(request(app).delete('/api/equipes/1'))).status, 409);
  });
});

describe('Engenharia: telemetria, pit stop transacional e análise', () => {
  let corridaId;

  before(async () => {
    const r = await comAdmin(request(app).post('/api/corridas')).send({
      circuitoId: 1, nome: `Corrida de teste ${sufixo}`, temporada: 2099, rodada: 1 + (sufixo % 30000),
      dataCorrida: '2099-01-01', totalVoltas: 10, status: 'EM_ANDAMENTO',
    });
    assert.equal(r.status, 201, JSON.stringify(r.body));
    corridaId = r.body.id;
    const p = await comAdmin(request(app).post(`/api/corridas/${corridaId}/participacoes`)).send({
      pilotoId: 1, posicaoLargada: 1, pneus: [{ compostoId: 1, jogos: 1 }, { compostoId: 3, jogos: 0 }],
    });
    assert.equal(p.status, 201, JSON.stringify(p.body));
  });

  after(async () => {
    await comAdmin(request(app).delete(`/api/corridas/${corridaId}`));
  });

  test('engenheiro registra voltas -> 201 e tempo total calculado', async () => {
    for (const numero of [1, 2, 3]) {
      const r = await comEng(request(app).post(`/api/corridas/${corridaId}/voltas`)).send({
        pilotoId: 1, numero, setor1Ms: 19000 + numero * 10, setor2Ms: 33000 - numero * 20, setor3Ms: 19000, compostoId: 2, idadePneu: numero,
      });
      assert.equal(r.status, 201, JSON.stringify(r.body));
      assert.equal(r.body.tempoVoltaMs, r.body.setor1Ms + r.body.setor2Ms + r.body.setor3Ms);
    }
  });

  test('volta repetida -> 409; piloto fora do grid -> 404', async () => {
    const volta = { pilotoId: 1, numero: 1, setor1Ms: 1, setor2Ms: 1, setor3Ms: 1, compostoId: 2 };
    assert.equal((await comEng(request(app).post(`/api/corridas/${corridaId}/voltas`)).send(volta)).status, 409);
    assert.equal((await comEng(request(app).post(`/api/corridas/${corridaId}/voltas`)).send({ ...volta, pilotoId: 2 })).status, 404);
  });

  test('pit stop sem pneu disponível -> 409 e nada é gravado (ROLLBACK)', async () => {
    const r = await comEng(request(app).post(`/api/corridas/${corridaId}/pit-stops`)).send({ pilotoId: 1, volta: 2, compostoId: 3 });
    assert.equal(r.status, 409);
    const voltas = await comEng(request(app).get(`/api/corridas/${corridaId}/voltas?pitStop=true`));
    assert.equal(voltas.body.totalElementos, 0);
  });

  test('pit stop com estoque -> 201, baixa de 1 jogo e volta marcada', async () => {
    const r = await comEng(request(app).post(`/api/corridas/${corridaId}/pit-stops`)).send({ pilotoId: 1, volta: 2, compostoId: 1 });
    assert.equal(r.status, 201, JSON.stringify(r.body));
    assert.equal(r.body.jogosRestantes, 0);
    const estoque = await comEng(request(app).get(`/api/corridas/${corridaId}/pneus?pilotoId=1`));
    assert.equal(estoque.body.find((e) => e.compostoId === 1).jogosDisponiveis, 0);
    const voltas = await comEng(request(app).get(`/api/corridas/${corridaId}/voltas?pitStop=true`));
    assert.equal(voltas.body.conteudo[0].numero, 2);
  });

  test('análise da corrida 1 traz volta ideal <= melhor volta', async () => {
    const r = await comEng(request(app).get('/api/corridas/1/analise'));
    assert.equal(r.status, 200);
    assert.ok(r.body.pilotos.length >= 5);
    for (const p of r.body.pilotos) {
      assert.ok(p.voltaIdealMs <= p.melhorVoltaMs);
      assert.ok(p.ritmoPorComposto.length >= 1);
    }
  });
});
