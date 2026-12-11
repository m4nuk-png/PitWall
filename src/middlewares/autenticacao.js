const jwt = require('jsonwebtoken');
const env = require('../config/env');
const AppError = require('../errors/AppError');

// Exige um token JWT válido no cabeçalho Authorization: Bearer <token>.
function autenticar(req, _res, next) {
  const [tipo, token] = (req.headers.authorization || '').split(' ');
  if (tipo !== 'Bearer' || !token) {
    return next(AppError.naoAutenticado());
  }
  try {
    const payload = jwt.verify(token, env.jwtSecret);
    req.usuario = { id: Number(payload.sub), email: payload.email, perfil: payload.perfil };
    next();
  } catch (e) {
    next(AppError.naoAutenticado(e.name === 'TokenExpiredError' ? 'Token expirado' : 'Token inválido'));
  }
}

// Exige que o usuário autenticado tenha um dos perfis informados.
function autorizar(...perfis) {
  return (req, _res, next) => {
    if (!req.usuario || !perfis.includes(req.usuario.perfil)) {
      return next(AppError.semPermissao());
    }
    next();
  };
}

module.exports = { autenticar, autorizar };
