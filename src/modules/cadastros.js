// Configuração dos CRUDs de cadastro (equipes, pilotos, circuitos e corridas).
const { z } = require('zod');
const { crudRouter } = require('./crud/crudRouter');

const texto = (max) => z.string().trim().min(1, 'Campo obrigatório').max(max);
const data = z.string().regex(/^\d{4}-\d{2}-\d{2}$/, 'Use o formato AAAA-MM-DD');

const equipes = crudRouter({
  tabela: 'equipe',
  naoEncontrado: (id) => `Equipe ${id} não encontrada`,
  campos: { nome: 'nome', paisSede: 'pais_sede', chefeEquipe: 'chefe_equipe', unidadePotencia: 'unidade_potencia' },
  schema: z.object({
    nome: texto(80),
    paisSede: texto(60),
    chefeEquipe: texto(80),
    unidadePotencia: texto(60),
  }),
  filtros: {
    nome: { coluna: 'nome', op: 'ilike', tipo: z.string() },
    paisSede: { coluna: 'pais_sede', op: 'ilike', tipo: z.string() },
  },
  ordenacaoPadrao: 'nome',
});

const pilotos = crudRouter({
  tabela: 'piloto',
  naoEncontrado: (id) => `Piloto ${id} não encontrado`,
  campos: {
    equipeId: 'equipe_id', nome: 'nome', sigla: 'sigla', numero: 'numero',
    nacionalidade: 'nacionalidade', dataNascimento: 'data_nascimento',
  },
  schema: z.object({
    equipeId: z.number().int().positive(),
    nome: texto(80),
    sigla: z.string().regex(/^[A-Z]{3}$/, 'A sigla deve ter 3 letras maiúsculas'),
    numero: z.number().int().min(1).max(99),
    nacionalidade: texto(60),
    dataNascimento: data,
  }),
  filtros: {
    equipeId: { coluna: 'equipe_id', op: 'eq', tipo: z.coerce.number().int().positive() },
    nacionalidade: { coluna: 'nacionalidade', op: 'ilike', tipo: z.string() },
    nome: { coluna: 'nome', op: 'ilike', tipo: z.string() },
  },
  ordenacaoPadrao: 'numero',
});

const circuitos = crudRouter({
  tabela: 'circuito',
  naoEncontrado: (id) => `Circuito ${id} não encontrado`,
  campos: { nome: 'nome', pais: 'pais', cidade: 'cidade', extensaoM: 'extensao_m', numeroCurvas: 'numero_curvas' },
  schema: z.object({
    nome: texto(80),
    pais: texto(60),
    cidade: texto(60),
    extensaoM: z.number().int().positive(),
    numeroCurvas: z.number().int().positive(),
  }),
  filtros: { pais: { coluna: 'pais', op: 'ilike', tipo: z.string() } },
  ordenacaoPadrao: 'nome',
});

const corridas = crudRouter({
  tabela: 'corrida',
  naoEncontrado: (id) => `Corrida ${id} não encontrada`,
  campos: {
    circuitoId: 'circuito_id', nome: 'nome', temporada: 'temporada', rodada: 'rodada',
    dataCorrida: 'data_corrida', totalVoltas: 'total_voltas', status: 'status',
  },
  schema: z.object({
    circuitoId: z.number().int().positive(),
    nome: texto(100),
    temporada: z.number().int().min(1950).max(2100),
    rodada: z.number().int().positive(),
    dataCorrida: data,
    totalVoltas: z.number().int().positive(),
    status: z.enum(['AGENDADA', 'EM_ANDAMENTO', 'FINALIZADA']).default('AGENDADA'),
  }),
  filtros: {
    temporada: { coluna: 'temporada', op: 'eq', tipo: z.coerce.number().int() },
    status: { coluna: 'status', op: 'eq', tipo: z.enum(['AGENDADA', 'EM_ANDAMENTO', 'FINALIZADA']) },
    circuitoId: { coluna: 'circuito_id', op: 'eq', tipo: z.coerce.number().int().positive() },
  },
  ordenacaoPadrao: 'dataCorrida',
});

module.exports = { equipes, pilotos, circuitos, corridas };
