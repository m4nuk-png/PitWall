// Mensagens de validação em português e "Campo obrigatório" para campos ausentes.
const { z } = require('zod');

z.config(z.locales.pt());
z.config({
  customError: (issue) => (issue.input === undefined ? 'Campo obrigatório' : undefined),
});
