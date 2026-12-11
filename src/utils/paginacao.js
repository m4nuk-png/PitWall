const { z } = require('zod');

// Parâmetros comuns de paginação: ?pagina=1&tamanho=10&ordenarPor=nome&direcao=asc
const paginacaoSchema = {
  pagina: z.coerce.number().int().min(1).default(1),
  tamanho: z.coerce.number().int().min(1).max(100).default(10),
  direcao: z.enum(['asc', 'desc']).default('asc'),
};

function montarPagina(linhas, total, { pagina, tamanho }) {
  return {
    conteudo: linhas,
    pagina,
    tamanho,
    totalElementos: total,
    totalPaginas: Math.ceil(total / tamanho),
  };
}

module.exports = { paginacaoSchema, montarPagina };
