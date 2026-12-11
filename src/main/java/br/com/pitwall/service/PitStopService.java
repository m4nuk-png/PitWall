package br.com.pitwall.service;

import br.com.pitwall.dto.EngenhariaDto.PitStopRequest;
import br.com.pitwall.dto.EngenhariaDto.PitStopResponse;
import br.com.pitwall.exception.ApiException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * Operação crítica do projeto: PIT STOP.
 * Dá baixa em 1 jogo de pneu e marca a volta como parada. @Transactional garante
 * que as duas alterações aconteçam juntas: qualquer exceção faz ROLLBACK de tudo.
 */
@Service
public class PitStopService {

    private final JdbcTemplate jdbc;
    private final EngenhariaService engenharia;

    public PitStopService(JdbcTemplate jdbc, EngenhariaService engenharia) {
        this.jdbc = jdbc;
        this.engenharia = engenharia;
    }

    @Transactional
    public PitStopResponse registrar(Long corridaId, PitStopRequest dados) {
        engenharia.exigirCorrida(corridaId);
        engenharia.exigirParticipacao(corridaId, dados.pilotoId());

        // 1. Trava a volta (FOR UPDATE) e confere se ela existe e ainda não tem parada.
        List<Map<String, Object>> volta = jdbc.queryForList(
                "SELECT id, pit_stop FROM volta WHERE corrida_id = ? AND piloto_id = ? AND numero = ? FOR UPDATE",
                corridaId, dados.pilotoId(), dados.volta());
        if (volta.isEmpty()) {
            throw ApiException.naoEncontrado("Volta " + dados.volta() + " do piloto " + dados.pilotoId() + " ainda não foi registrada");
        }
        if (Boolean.TRUE.equals(volta.get(0).get("pit_stop"))) {
            throw ApiException.conflito("A volta " + dados.volta() + " já tem um pit stop registrado");
        }

        // 2. Trava o estoque: dois pit stops simultâneos não conseguem usar o mesmo jogo.
        List<Map<String, Object>> estoque = jdbc.queryForList("""
                SELECT e.jogos_disponiveis, c.nome FROM estoque_pneu e
                JOIN composto_pneu c ON c.id = e.composto_id
                WHERE e.corrida_id = ? AND e.piloto_id = ? AND e.composto_id = ? FOR UPDATE OF e""",
                corridaId, dados.pilotoId(), dados.compostoId());
        if (estoque.isEmpty()) {
            throw ApiException.naoEncontrado("Composto " + dados.compostoId() + " não está no estoque do piloto");
        }
        String composto = (String) estoque.get(0).get("nome");
        if (((Number) estoque.get(0).get("jogos_disponiveis")).intValue() == 0) {
            throw ApiException.conflito("Sem jogos de " + composto + " disponíveis para o piloto " + dados.pilotoId());
        }

        // 3. As duas escritas da transação.
        jdbc.update("UPDATE volta SET pit_stop = true WHERE id = ?", volta.get(0).get("id"));
        Integer restantes = jdbc.queryForObject("""
                UPDATE estoque_pneu SET jogos_disponiveis = jogos_disponiveis - 1
                WHERE corrida_id = ? AND piloto_id = ? AND composto_id = ?
                RETURNING jogos_disponiveis""", Integer.class, corridaId, dados.pilotoId(), dados.compostoId());

        return new PitStopResponse(corridaId, dados.pilotoId(), dados.volta(), composto, restantes);
    }
}
