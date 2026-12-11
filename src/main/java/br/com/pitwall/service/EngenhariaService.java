package br.com.pitwall.service;

import br.com.pitwall.dto.EngenhariaDto.ParticipacaoRequest;
import br.com.pitwall.dto.EngenhariaDto.PneuInicial;
import br.com.pitwall.dto.EngenhariaDto.VoltaRequest;
import br.com.pitwall.dto.Pagina;
import br.com.pitwall.exception.ApiException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Grid de largada, telemetria por volta e estoque de pneus.
 * Usa SQL direto (JdbcTemplate) porque essas tabelas têm chaves compostas
 * e o tempo da volta vem da view vw_volta.
 */
@Service
public class EngenhariaService {

    private final JdbcTemplate jdbc;

    public EngenhariaService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // ---------------------------------------------------------------- validações comuns

    public Map<String, Object> exigirCorrida(Long corridaId) {
        List<Map<String, Object>> linhas = jdbc.queryForList(
                "SELECT id, status, total_voltas FROM corrida WHERE id = ?", corridaId);
        if (linhas.isEmpty()) throw ApiException.naoEncontrado("Corrida " + corridaId + " não encontrada");
        return linhas.get(0);
    }

    public void exigirParticipacao(Long corridaId, Long pilotoId) {
        Integer existe = jdbc.queryForObject(
                "SELECT count(*) FROM participacao WHERE corrida_id = ? AND piloto_id = ?", Integer.class, corridaId, pilotoId);
        if (existe == null || existe == 0) {
            throw ApiException.naoEncontrado("Piloto " + pilotoId + " não participa da corrida " + corridaId);
        }
    }

    // ---------------------------------------------------------------- grid

    public List<Map<String, Object>> listarParticipacoes(Long corridaId) {
        exigirCorrida(corridaId);
        return jdbc.queryForList("""
                SELECT pa.piloto_id AS "pilotoId", p.sigla, p.nome, e.nome AS equipe,
                       pa.posicao_largada AS "posicaoLargada", pa.posicao_final AS "posicaoFinal",
                       pa.status_final AS "statusFinal"
                FROM participacao pa
                JOIN piloto p ON p.id = pa.piloto_id
                JOIN equipe e ON e.id = p.equipe_id
                WHERE pa.corrida_id = ?
                ORDER BY pa.posicao_final NULLS LAST, pa.posicao_largada""", corridaId);
    }

    /** Inscreve o piloto e cria o estoque de pneus dele na MESMA transação. */
    @Transactional
    public Map<String, Object> inscrever(Long corridaId, ParticipacaoRequest dados) {
        exigirCorrida(corridaId);
        jdbc.update("INSERT INTO participacao (corrida_id, piloto_id, posicao_largada) VALUES (?, ?, ?)",
                corridaId, dados.pilotoId(), dados.posicaoLargada());
        if (dados.pneus() != null && !dados.pneus().isEmpty()) {
            for (PneuInicial pneu : dados.pneus()) {
                jdbc.update("INSERT INTO estoque_pneu (corrida_id, piloto_id, composto_id, jogos_disponiveis) VALUES (?, ?, ?, ?)",
                        corridaId, dados.pilotoId(), pneu.compostoId(), pneu.jogos());
            }
        } else {
            // Padrão: 2 jogos de cada composto e 1 de chuva extrema.
            jdbc.update("""
                    INSERT INTO estoque_pneu (corrida_id, piloto_id, composto_id, jogos_disponiveis)
                    SELECT ?, ?, id, CASE nome WHEN 'WET' THEN 1 ELSE 2 END FROM composto_pneu""",
                    corridaId, dados.pilotoId());
        }
        return Map.of("corridaId", corridaId, "pilotoId", dados.pilotoId(), "posicaoLargada", dados.posicaoLargada());
    }

    // ---------------------------------------------------------------- telemetria

    public Pagina<Map<String, Object>> listarVoltas(Long corridaId, Long pilotoId, Integer compostoId, Boolean pitStop,
                                                    int pagina, int tamanho, String direcao) {
        exigirCorrida(corridaId);
        if (pagina < 1 || tamanho < 1 || tamanho > 100) {
            throw ApiException.requisicaoInvalida("Use pagina >= 1 e tamanho entre 1 e 100");
        }
        StringBuilder where = new StringBuilder("v.corrida_id = ?");
        List<Object> params = new ArrayList<>(List.of(corridaId));
        if (pilotoId != null) { where.append(" AND v.piloto_id = ?"); params.add(pilotoId); }
        if (compostoId != null) { where.append(" AND v.composto_id = ?"); params.add(compostoId); }
        if (pitStop != null) { where.append(" AND v.pit_stop = ?"); params.add(pitStop); }

        Long total = jdbc.queryForObject("SELECT count(*) FROM volta v WHERE " + where, Long.class, params.toArray());
        String ordem = "desc".equalsIgnoreCase(direcao) ? "DESC" : "ASC";
        List<Object> paramsPagina = new ArrayList<>(params);
        paramsPagina.add(tamanho);
        paramsPagina.add((pagina - 1) * tamanho);
        List<Map<String, Object>> voltas = jdbc.queryForList("""
                SELECT v.id, v.piloto_id AS "pilotoId", p.sigla, v.numero,
                       v.setor1_ms AS "setor1Ms", v.setor2_ms AS "setor2Ms", v.setor3_ms AS "setor3Ms",
                       v.tempo_volta_ms AS "tempoVoltaMs", c.nome AS composto,
                       v.idade_pneu AS "idadePneu", v.pit_stop AS "pitStop"
                FROM vw_volta v
                JOIN piloto p ON p.id = v.piloto_id
                JOIN composto_pneu c ON c.id = v.composto_id
                WHERE """ + " " + where + " ORDER BY v.numero " + ordem + ", p.sigla LIMIT ? OFFSET ?",
                paramsPagina.toArray());
        long totalElementos = total == null ? 0 : total;
        return new Pagina<>(voltas, pagina, tamanho, totalElementos, (int) Math.ceil(totalElementos / (double) tamanho));
    }

    /** Registra uma volta; só em corrida EM_ANDAMENTO e para piloto que está no grid. */
    public Map<String, Object> registrarVolta(Long corridaId, VoltaRequest v) {
        Map<String, Object> corrida = exigirCorrida(corridaId);
        if (!"EM_ANDAMENTO".equals(corrida.get("status"))) {
            throw ApiException.conflito("Só é possível registrar voltas em corridas EM_ANDAMENTO");
        }
        int totalVoltas = ((Number) corrida.get("total_voltas")).intValue();
        if (v.numero() > totalVoltas) {
            throw ApiException.requisicaoInvalida("A corrida tem apenas " + totalVoltas + " voltas");
        }
        exigirParticipacao(corridaId, v.pilotoId());
        return jdbc.queryForMap("""
                INSERT INTO volta (corrida_id, piloto_id, numero, setor1_ms, setor2_ms, setor3_ms, composto_id, idade_pneu)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                RETURNING id, piloto_id AS "pilotoId", numero, setor1_ms AS "setor1Ms", setor2_ms AS "setor2Ms",
                          setor3_ms AS "setor3Ms", setor1_ms + setor2_ms + setor3_ms AS "tempoVoltaMs",
                          composto_id AS "compostoId", idade_pneu AS "idadePneu", pit_stop AS "pitStop\"""",
                corridaId, v.pilotoId(), v.numero(), v.setor1Ms(), v.setor2Ms(), v.setor3Ms(), v.compostoId(),
                v.idadePneu() == null ? 0 : v.idadePneu());
    }

    // ---------------------------------------------------------------- pneus

    public List<Map<String, Object>> listarPneus(Long corridaId, Long pilotoId) {
        exigirCorrida(corridaId);
        return jdbc.queryForList("""
                SELECT e.piloto_id AS "pilotoId", p.sigla, c.id AS "compostoId", c.nome AS composto,
                       c.cor, e.jogos_disponiveis AS "jogosDisponiveis"
                FROM estoque_pneu e
                JOIN piloto p ON p.id = e.piloto_id
                JOIN composto_pneu c ON c.id = e.composto_id
                WHERE e.corrida_id = ? AND (?::bigint IS NULL OR e.piloto_id = ?)
                ORDER BY p.sigla, c.id""", corridaId, pilotoId, pilotoId);
    }

    public List<Map<String, Object>> listarCompostos() {
        return jdbc.queryForList("SELECT id, nome, cor, tipo FROM composto_pneu ORDER BY id");
    }
}
