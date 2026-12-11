const AppError = require('../errors/AppError');

// Valida body, query ou params com um schema Zod. Em caso de erro, responde 400
// com a lista de campos inválidos. Os valores validados substituem os originais.
function validar(schema, origem = 'body') {
  return (req, _res, next) => {
    const resultado = schema.safeParse(req[origem] ?? {});
    if (!resultado.success) {
      const detalhes = resultado.error.issues.map((i) => ({
        campo: i.path.join('.') || origem,
        mensagem: i.message,
      }));
      return next(AppError.requisicaoInvalida('Dados inválidos', detalhes));
    }
    // Express 5: req.query é somente leitura, por isso guardamos em req.validado.
    req.validado = { ...(req.validado || {}), [origem]: resultado.data };
    next();
  };
}

module.exports = validar;
