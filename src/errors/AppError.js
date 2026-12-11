// Erro de negócio com status HTTP. O handler global transforma em JSON padronizado.
class AppError extends Error {
  constructor(status, mensagem, detalhes) {
    super(mensagem);
    this.status = status;
    this.detalhes = detalhes;
  }

  static requisicaoInvalida(msg, detalhes) { return new AppError(400, msg, detalhes); }
  static naoAutenticado(msg = 'Token de acesso ausente ou inválido') { return new AppError(401, msg); }
  static semPermissao(msg = 'Seu perfil não tem permissão para esta operação') { return new AppError(403, msg); }
  static naoEncontrado(msg) { return new AppError(404, msg); }
  static conflito(msg, detalhes) { return new AppError(409, msg, detalhes); }
}

module.exports = AppError;
