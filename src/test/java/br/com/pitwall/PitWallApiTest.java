package br.com.pitwall;

import br.com.pitwall.config.ArquivoEnv;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/**
 * Testes de integração da API contra o PostgreSQL configurado no .env.
 * Pré-requisito: banco criado com database/01_ddl.sql, 02_dml.sql e 03_indices.sql.
 * Execução: ./mvnw test
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class PitWallApiTest {

    static {
        ArquivoEnv.carregar(); // mesmo .env usado pela aplicação
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Value("${pitwall.admin.email}") String adminEmail;
    @Value("${pitwall.admin.senha}") String adminSenha;

    final long sufixo = System.currentTimeMillis();
    final String emailEng = "eng." + sufixo + "@pitwall.dev";
    String tokenAdmin;
    String tokenEng;
    Long corridaTeste;

    @BeforeAll
    void prepararUsuarios() throws Exception {
        tokenAdmin = login(adminEmail, adminSenha);
        assertEquals(201, chamar(post("/api/auth/cadastro"), null,
                Map.of("nome", "Engenheira Teste", "email", emailEng, "senha", "senhaForte123")).getResponse().getStatus());
        tokenEng = login(emailEng, "senhaForte123");
    }

    @AfterAll
    void limpar() {
        jdbc.update("DELETE FROM usuario WHERE email = ?", emailEng);
        if (corridaTeste != null) jdbc.update("DELETE FROM corrida WHERE id = ?", corridaTeste);
    }

    // ------------------------------------------------------------ sucesso

    @Test @Order(1)
    void rotaProtegidaComToken200() throws Exception {
        JsonNode me = corpo(chamar(get("/api/auth/me"), tokenEng, null), 200);
        assertEquals(emailEng, me.get("email").asText());
        assertEquals("ENGENHEIRO", me.get("perfil").asText());
        assertNull(me.get("senhaHash"), "o hash da senha não pode sair na resposta");
    }

    // ------------------------------------------------------------ erros esperados

    @Test @Order(2)
    void semToken401() throws Exception {
        JsonNode erro = corpo(chamar(get("/api/equipes"), null, null), 401);
        assertFormatoPadrao(erro, 401);
    }

    @Test @Order(3)
    void tokenAdulterado401() throws Exception {
        corpo(chamar(get("/api/equipes"), "abc.def.ghi", null), 401);
    }

    @Test @Order(4)
    void perfilErrado403() throws Exception {
        assertFormatoPadrao(corpo(chamar(delete("/api/equipes/1"), tokenEng, null), 403), 403);
    }

    @Test @Order(5)
    void dadosInvalidos400() throws Exception {
        JsonNode erro = corpo(chamar(post("/api/pilotos"), tokenAdmin, Map.of("nome", "X", "sigla", "abc", "numero", 150)), 400);
        assertFormatoPadrao(erro, 400);
        String campos = erro.get("detalhes").toString();
        for (String c : new String[]{"equipeId", "sigla", "numero", "nacionalidade", "dataNascimento"}) {
            assertTrue(campos.contains(c), "faltou o campo " + c);
        }
    }

    @Test @Order(6)
    void naoEncontrado404() throws Exception {
        JsonNode erro = corpo(chamar(get("/api/pilotos/999999"), tokenEng, null), 404);
        assertEquals("Piloto 999999 não encontrado", erro.get("mensagem").asText());
    }

    @Test @Order(7)
    void loginComSenhaErrada401EEmailRepetido409() throws Exception {
        corpo(chamar(post("/api/auth/login"), null, Map.of("email", emailEng, "senha", "errada123")), 401);
        corpo(chamar(post("/api/auth/cadastro"), null, Map.of("nome", "Outra", "email", emailEng, "senha", "senhaForte123")), 409);
    }

    // ------------------------------------------------------------ CRUD, paginação e filtros

    @Test @Order(8)
    void cicloCompletoDeEquipe() throws Exception {
        Map<String, Object> nova = Map.of("nome", "Equipe Teste " + sufixo, "paisSede", "Brasil",
                "chefeEquipe", "Teste", "unidadePotencia", "Aurora V6");
        long id = corpo(chamar(post("/api/equipes"), tokenAdmin, nova), 201).get("id").asLong();
        corpo(chamar(post("/api/equipes"), tokenAdmin, nova), 409); // nome duplicado

        Map<String, Object> alterada = new java.util.HashMap<>(nova);
        alterada.put("paisSede", "Portugal");
        assertEquals("Portugal", corpo(chamar(put("/api/equipes/" + id), tokenAdmin, alterada), 200).get("paisSede").asText());

        assertEquals(204, chamar(delete("/api/equipes/" + id), tokenAdmin, null).getResponse().getStatus());
        corpo(chamar(get("/api/equipes/" + id), tokenAdmin, null), 404);
    }

    @Test @Order(9)
    void paginacaoEFiltros() throws Exception {
        JsonNode pagina = corpo(chamar(get("/api/pilotos?pagina=2&tamanho=3&ordenarPor=nome"), tokenEng, null), 200);
        assertEquals(2, pagina.get("pagina").asInt());
        assertEquals(3, pagina.get("conteudo").size());
        assertEquals(10, pagina.get("totalElementos").asInt());

        JsonNode equipe1 = corpo(chamar(get("/api/pilotos?equipeId=1"), tokenEng, null), 200);
        assertEquals(2, equipe1.get("totalElementos").asInt(), "cada equipe tem 2 pilotos");
    }

    @Test @Order(10)
    void fkInexistente400EExcluirEquipeComPilotos409() throws Exception {
        corpo(chamar(post("/api/pilotos"), tokenAdmin, Map.of("equipeId", 999999, "nome", "Órfão", "sigla", "ORF",
                "numero", 98, "nacionalidade", "Brasil", "dataNascimento", "2004-01-01")), 400);
        corpo(chamar(delete("/api/equipes/1"), tokenAdmin, null), 409);
    }

    // ------------------------------------------------------------ engenharia

    @Test @Order(11)
    void pitStopTransacional() throws Exception {
        corridaTeste = corpo(chamar(post("/api/corridas"), tokenAdmin, Map.of("circuitoId", 1, "nome", "Corrida teste " + sufixo,
                "temporada", 2099, "rodada", 1 + sufixo % 30000, "dataCorrida", "2099-01-01", "totalVoltas", 10,
                "status", "EM_ANDAMENTO")), 201).get("id").asLong();
        String base = "/api/corridas/" + corridaTeste;
        corpo(chamar(post(base + "/participacoes"), tokenAdmin, Map.of("pilotoId", 1, "posicaoLargada", 1,
                "pneus", new Object[]{Map.of("compostoId", 1, "jogos", 1), Map.of("compostoId", 3, "jogos", 0)})), 201);

        JsonNode volta = corpo(chamar(post(base + "/voltas"), tokenEng, Map.of("pilotoId", 1, "numero", 2,
                "setor1Ms", 19000, "setor2Ms", 33000, "setor3Ms", 19000, "compostoId", 2, "idadePneu", 2)), 201);
        assertEquals(71000, volta.get("tempoVoltaMs").asInt());

        // Sem HARD: 409 e nada é gravado (ROLLBACK)
        corpo(chamar(post(base + "/pit-stops"), tokenEng, Map.of("pilotoId", 1, "volta", 2, "compostoId", 3)), 409);
        assertEquals(0, corpo(chamar(get(base + "/voltas?pitStop=true"), tokenEng, null), 200).get("totalElementos").asInt());

        // Com SOFT: 201, baixa de 1 jogo e volta marcada
        JsonNode pit = corpo(chamar(post(base + "/pit-stops"), tokenEng, Map.of("pilotoId", 1, "volta", 2, "compostoId", 1)), 201);
        assertEquals(0, pit.get("jogosRestantes").asInt());
        assertEquals(1, corpo(chamar(get(base + "/voltas?pitStop=true"), tokenEng, null), 200).get("totalElementos").asInt());
    }

    @Test @Order(12)
    void analiseDaCorrida() throws Exception {
        JsonNode analise = corpo(chamar(get("/api/corridas/1/analise"), tokenEng, null), 200);
        assertEquals(10, analise.get("pilotos").size());
        for (JsonNode p : analise.get("pilotos")) {
            assertTrue(p.get("voltaIdealMs").asInt() <= p.get("melhorVoltaMs").asInt());
            assertTrue(p.get("ritmoPorComposto").size() >= 1);
        }
    }

    // ------------------------------------------------------------ utilitários

    private String login(String email, String senha) throws Exception {
        return corpo(chamar(post("/api/auth/login"), null, Map.of("email", email, "senha", senha)), 200).get("token").asText();
    }

    private MvcResult chamar(MockHttpServletRequestBuilder req, String token, Object body) throws Exception {
        if (token != null) req.header("Authorization", "Bearer " + token);
        if (body != null) req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        return mvc.perform(req).andReturn();
    }

    private JsonNode corpo(MvcResult r, int statusEsperado) throws Exception {
        String texto = r.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertEquals(statusEsperado, r.getResponse().getStatus(), texto);
        return texto.isBlank() ? null : json.readTree(texto);
    }

    private static void assertFormatoPadrao(JsonNode erro, int status) {
        assertEquals(status, erro.get("status").asInt());
        for (String campo : new String[]{"erro", "mensagem", "caminho", "timestamp"}) {
            assertNotNull(erro.get(campo), "faltou " + campo);
        }
    }
}
