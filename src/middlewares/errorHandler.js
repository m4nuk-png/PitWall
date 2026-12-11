const { STATUS_CODES } = require('node:http');
const AppError = require('../errors/AppError');

// Traduz erros do PostgreSQL (SQLSTATE) em respostas HTTP previsíveis.
function traduzirErroPostgres(err) {
  switch (err.code) {
    case '23505': // unique_violation
      return new AppError(409, 'Registro duplicado: já existe um registro com estes dados', { restricao: err.constraint });
    case '23503': // foreign_key_violation
      if (/still referenced/.test(err.detail || '')) {
        return new AppError(409, 'Não é possível excluir: existem registros vinculados a este item', { restricao: err.constraint });
      }
      return new AppError(400, 'Referência inexistente: verifique os IDs informados', { restricao: err.constraint });
    case '23514': // check_violation
      return new AppError(400, 'Valor fora das regras permitidas', { restricao: err.constraint });
    case '23502': // not_null_violation
      return new AppError(400, `Campo obrigatório ausente: ${err.column}`);
    case '22P02': // invalid_text_representation
    case '22003': // numeric_value_out_of_range
      return new AppError(400, 'Valor em formato inválido');
    default:
      return null;
  }
}

// 404 para rotas que não existem.
function rotaNaoEncontrada(req, _res, next) {
  next(AppError.naoEncontrado(`Rota ${req.method} ${req.originalUrl} não existe`));
}

// Tratamento global de exceções: toda resposta de erro tem o mesmo formato.
// eslint-disable-next-line no-unused-vars
function errorHandler(err, req, res, _next) {
  let erro = err;

  if (err.type === 'entity.parse.failed') {
    erro = AppError.requisicaoInvalida('JSON malformado no corpo da requisição');
  } else if (!(err instanceof AppError)) {
    erro = traduzirErroPostgres(err) || err;
  }

  const status = erro instanceof AppError ? erro.status : 500;
  if (status === 500) {
    console.error(err);
  }

  const corpo = {
    status,
    erro: STATUS_CODES[status],
    mensagem: status === 500 ? 'Erro interno inesperado. Tente novamente mais tarde.' : erro.message,
    caminho: req.originalUrl,
    timestamp: new Date().toISOString(),
  };
  if (erro.detalhes) corpo.detalhes = erro.detalhes;

  res.status(status).json(corpo);
}

module.exports = { errorHandler, rotaNaoEncontrada };
