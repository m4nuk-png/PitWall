const env = require('./config/env');
const app = require('./app');
const { garantirAdmin } = require('./modules/auth/auth.routes');

async function iniciar() {
  try {
    if (await garantirAdmin()) console.log(`Usuário ADMIN inicial criado: ${env.admin.email}`);
  } catch (e) {
    console.error('Não foi possível criar o ADMIN inicial (o banco está acessível e com as tabelas criadas?):', e.message);
  }
  app.listen(env.porta, () => {
    console.log(`PitWall API rodando em http://localhost:${env.porta} (Swagger em /docs)`);
  });
}

iniciar();
