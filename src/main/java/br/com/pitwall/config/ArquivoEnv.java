package br.com.pitwall.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Carrega o arquivo .env antes de o Spring iniciar.
 *
 * Funciona igual no terminal (./mvnw spring-boot:run) e no IntelliJ (Run em PitWallApplication),
 * mesmo que a pasta de trabalho da IDE não seja a raiz do projeto: procura o .env na pasta atual,
 * nas pastas acima dela e na raiz do projeto (a partir de target/classes).
 * Variáveis de ambiente reais (ex.: as do Render) têm prioridade e nunca são sobrescritas.
 */
public final class ArquivoEnv {

    private ArquivoEnv() {}

    public static void carregar() {
        Path env = localizar();
        if (env == null) {
            System.out.println("[PitWall] Arquivo .env não encontrado. Usando variáveis de ambiente e valores padrão. "
                    + "Para rodar localmente: cp .env.example .env (na raiz do projeto).");
            return;
        }
        try {
            for (String linha : Files.readAllLines(env, StandardCharsets.UTF_8)) {
                String texto = linha.strip();
                int igual = texto.indexOf('=');
                if (texto.isEmpty() || texto.startsWith("#") || igual < 1) continue;
                String chave = texto.substring(0, igual).strip();
                String valor = texto.substring(igual + 1).strip();
                if (valor.length() >= 2 && (valor.startsWith("\"") && valor.endsWith("\"") || valor.startsWith("'") && valor.endsWith("'"))) {
                    valor = valor.substring(1, valor.length() - 1);
                }
                if (System.getenv(chave) == null && System.getProperty(chave) == null) {
                    System.setProperty(chave, valor);
                }
            }
            System.out.println("[PitWall] Configuração carregada de " + env.toAbsolutePath());
        } catch (IOException e) {
            System.out.println("[PitWall] Não foi possível ler " + env + ": " + e.getMessage());
        }
    }

    private static Path localizar() {
        Set<Path> candidatas = new LinkedHashSet<>();
        Path pasta = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        for (int i = 0; i < 4 && pasta != null; i++, pasta = pasta.getParent()) {
            candidatas.add(pasta.resolve(".env"));
        }
        candidatas.addAll(raizDoProjeto());
        for (Path p : candidatas) {
            if (Files.isRegularFile(p)) return p;
        }
        return null;
    }

    /** target/classes -> raiz do projeto (caso a IDE rode com outra pasta de trabalho). */
    private static List<Path> raizDoProjeto() {
        List<Path> lista = new ArrayList<>();
        try {
            Path classes = Path.of(ArquivoEnv.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            Path atual = classes;
            for (int i = 0; i < 3 && atual != null; i++, atual = atual.getParent()) {
                lista.add(atual.resolve(".env"));
            }
        } catch (Exception ignorado) {
            // sem localização de código: segue só com a pasta atual
        }
        return lista;
    }
}
