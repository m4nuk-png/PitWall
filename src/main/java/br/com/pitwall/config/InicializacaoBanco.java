package br.com.pitwall.config;

import br.com.pitwall.service.AuthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

/**
 * Executa ao iniciar a API:
 * 1. (só com DB_SETUP=true, na nuvem) roda database/01, 02 e 03 se o banco estiver vazio;
 * 2. cria o usuário ADMIN definido em ADMIN_EMAIL / ADMIN_PASSWORD, se ainda não existir.
 */
@Component
public class InicializacaoBanco implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(InicializacaoBanco.class);

    private final DataSource dataSource;
    private final JdbcTemplate jdbc;
    private final AuthService authService;

    @Value("${pitwall.db-setup}") private boolean dbSetup;
    @Value("${pitwall.admin.nome}") private String adminNome;
    @Value("${pitwall.admin.email}") private String adminEmail;
    @Value("${pitwall.admin.senha}") private String adminSenha;

    public InicializacaoBanco(DataSource dataSource, JdbcTemplate jdbc, AuthService authService) {
        this.dataSource = dataSource;
        this.jdbc = jdbc;
        this.authService = authService;
    }

    @Override
    public void run(String... args) {
        if (dbSetup) {
            Boolean existe = jdbc.queryForObject("SELECT to_regclass('public.equipe') IS NOT NULL", Boolean.class);
            if (Boolean.FALSE.equals(existe)) {
                ResourceDatabasePopulator scripts = new ResourceDatabasePopulator(
                        new FileSystemResource("database/01_ddl.sql"),
                        new FileSystemResource("database/02_dml.sql"),
                        new FileSystemResource("database/03_indices.sql"));
                scripts.setSqlScriptEncoding("UTF-8");
                scripts.execute(dataSource);
                log.info("Banco vazio: scripts 01, 02 e 03 executados.");
            }
        }
        if (authService.garantirAdmin(adminNome, adminEmail, adminSenha)) {
            log.info("Usuário ADMIN inicial criado: {}", adminEmail);
        }
    }
}
