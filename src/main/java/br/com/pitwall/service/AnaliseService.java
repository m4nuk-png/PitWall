package br.com.pitwall.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Análise de performance de uma corrida (o "relatório do engenheiro").
 * Usa só voltas representativas: exclui a volta 1 (largada) e as voltas com pit stop.
 *
 * - melhor volta e ritmo médio de cada piloto;
 * - consistência = desvio padrão dos tempos;
 * - volta ideal = soma dos melhores setores (quanto o piloto ainda pode ganhar);
 * - degradação = inclinação da reta tempo x idade do pneu (ms perdidos por volta de uso).
 */
@Service
public class AnaliseService {

    private final JdbcTemplate jdbc;
    private final EngenhariaService engenharia;

    public AnaliseService(JdbcTemplate jdbc, EngenhariaService engenharia) {
        this.jdbc = jdbc;
        this.engenharia = engenharia;
    }

    public Map<String, Object> analisar(Long corridaId) {
        engenharia.exigirCorrida(corridaId);

        List<Map<String, Object>> pilotos = jdbc.queryForList("""
                WITH representativas AS (
                    SELECT * FROM vw_volta WHERE corrida_id = ? AND numero > 1 AND NOT pit_stop
                ),
                melhor AS (
                    SELECT DISTINCT ON (piloto_id) piloto_id, numero, tempo_volta_ms
                    FROM representativas ORDER BY piloto_id, tempo_volta_ms, numero
                )
                SELECT p.id AS "pilotoId", p.sigla, p.nome, e.nome AS equipe,
                       count(*)::int AS "voltasRepresentativas",
                       m.tempo_volta_ms AS "melhorVoltaMs", m.numero AS "melhorVoltaNumero",
                       round(avg(r.tempo_volta_ms))::int AS "ritmoMedioMs",
                       round(stddev_samp(r.tempo_volta_ms))::int AS "consistenciaDesvioMs",
                       min(r.setor1_ms) AS "melhorSetor1Ms", min(r.setor2_ms) AS "melhorSetor2Ms",
                       min(r.setor3_ms) AS "melhorSetor3Ms",
                       (min(r.setor1_ms) + min(r.setor2_ms) + min(r.setor3_ms))::int AS "voltaIdealMs"
                FROM representativas r
                JOIN melhor m ON m.piloto_id = r.piloto_id
                JOIN piloto p ON p.id = r.piloto_id
                JOIN equipe e ON e.id = p.equipe_id
                GROUP BY p.id, p.sigla, p.nome, e.nome, m.tempo_volta_ms, m.numero
                ORDER BY m.tempo_volta_ms""", corridaId);

        List<Map<String, Object>> stints = jdbc.queryForList("""
                SELECT v.piloto_id AS "pilotoId", c.nome AS composto, count(*)::int AS voltas,
                       round(avg(v.tempo_volta_ms))::int AS "ritmoMedioMs",
                       round(regr_slope(v.tempo_volta_ms, v.idade_pneu)::numeric, 1) AS "degradacaoMsPorVolta"
                FROM vw_volta v
                JOIN composto_pneu c ON c.id = v.composto_id
                WHERE v.corrida_id = ? AND v.numero > 1 AND NOT v.pit_stop
                GROUP BY v.piloto_id, c.id, c.nome
                ORDER BY v.piloto_id, c.id""", corridaId);

        Map<String, Object> resposta = new LinkedHashMap<>();
        resposta.put("corridaId", corridaId);
        resposta.put("criterio", "Voltas representativas: exclui a volta 1 e as voltas com pit stop");
        if (pilotos.isEmpty()) {
            resposta.put("voltaMaisRapida", null);
            resposta.put("voltaIdealDaCorridaMs", null);
            resposta.put("pilotos", List.of());
            return resposta;
        }

        int melhorGeral = inteiro(pilotos.get(0), "melhorVoltaMs");
        int idealCorrida = menor(pilotos, "melhorSetor1Ms") + menor(pilotos, "melhorSetor2Ms") + menor(pilotos, "melhorSetor3Ms");
        Map<String, Object> primeiro = pilotos.get(0);
        resposta.put("voltaMaisRapida", Map.of("pilotoId", primeiro.get("pilotoId"), "sigla", primeiro.get("sigla"),
                "tempoMs", melhorGeral, "volta", primeiro.get("melhorVoltaNumero")));
        resposta.put("voltaIdealDaCorridaMs", idealCorrida);

        for (Map<String, Object> p : pilotos) {
            p.put("gapParaMelhorMs", inteiro(p, "melhorVoltaMs") - melhorGeral);
            p.put("tempoPerdidoVsIdealMs", inteiro(p, "melhorVoltaMs") - inteiro(p, "voltaIdealMs"));
            p.put("ritmoPorComposto", stints.stream()
                    .filter(s -> s.get("pilotoId").equals(p.get("pilotoId")))
                    .map(s -> { Map<String, Object> c = new LinkedHashMap<>(s); c.remove("pilotoId"); return c; })
                    .toList());
        }
        resposta.put("pilotos", pilotos);
        return resposta;
    }

    private static int inteiro(Map<String, Object> linha, String campo) {
        return ((Number) linha.get(campo)).intValue();
    }

    private static int menor(List<Map<String, Object>> linhas, String campo) {
        return linhas.stream().mapToInt(l -> inteiro(l, campo)).min().orElse(0);
    }
}
