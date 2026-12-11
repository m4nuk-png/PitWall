package br.com.pitwall.controller;

import br.com.pitwall.dto.EngenhariaDto.ParticipacaoRequest;
import br.com.pitwall.dto.EngenhariaDto.PitStopRequest;
import br.com.pitwall.dto.EngenhariaDto.PitStopResponse;
import br.com.pitwall.dto.EngenhariaDto.VoltaRequest;
import br.com.pitwall.dto.Pagina;
import br.com.pitwall.service.AnaliseService;
import br.com.pitwall.service.EngenhariaService;
import br.com.pitwall.service.PitStopService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Rotas de engenharia de pista de uma corrida: grid, telemetria, pneus, pit stop e análise. */
@RestController
@RequestMapping("/api")
@Tag(name = "Engenharia", description = "Grid, telemetria, pneus, pit stops e análise de performance")
public class EngenhariaController {

    private final EngenhariaService engenharia;
    private final PitStopService pitStops;
    private final AnaliseService analise;

    public EngenhariaController(EngenhariaService engenharia, PitStopService pitStops, AnaliseService analise) {
        this.engenharia = engenharia;
        this.pitStops = pitStops;
        this.analise = analise;
    }

    @GetMapping("/corridas/{id}/participacoes")
    @Operation(summary = "Grid de largada e resultado")
    public List<Map<String, Object>> participacoes(@PathVariable Long id) {
        return engenharia.listarParticipacoes(id);
    }

    @PostMapping("/corridas/{id}/participacoes")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Inscreve um piloto e cria o estoque de pneus dele na mesma transação (ADMIN)")
    public Map<String, Object> inscrever(@PathVariable Long id, @Valid @RequestBody ParticipacaoRequest dados) {
        return engenharia.inscrever(id, dados);
    }

    @GetMapping("/corridas/{id}/voltas")
    @Operation(summary = "Telemetria por volta (tempo total = soma dos setores, calculado na view vw_volta)")
    public Pagina<Map<String, Object>> voltas(@PathVariable Long id,
                                              @RequestParam(required = false) Long pilotoId,
                                              @RequestParam(required = false) Integer compostoId,
                                              @RequestParam(required = false) Boolean pitStop,
                                              @RequestParam(defaultValue = "1") int pagina,
                                              @RequestParam(defaultValue = "20") int tamanho,
                                              @RequestParam(defaultValue = "asc") String direcao) {
        return engenharia.listarVoltas(id, pilotoId, compostoId, pitStop, pagina, tamanho, direcao);
    }

    @PostMapping("/corridas/{id}/voltas")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENGENHEIRO')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registra a telemetria de uma volta (corrida EM_ANDAMENTO)")
    public Map<String, Object> registrarVolta(@PathVariable Long id, @Valid @RequestBody VoltaRequest dados) {
        return engenharia.registrarVolta(id, dados);
    }

    @GetMapping("/corridas/{id}/pneus")
    @Operation(summary = "Estoque de pneus dos pilotos na corrida")
    public List<Map<String, Object>> pneus(@PathVariable Long id, @RequestParam(required = false) Long pilotoId) {
        return engenharia.listarPneus(id, pilotoId);
    }

    @PostMapping("/corridas/{id}/pit-stops")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENGENHEIRO')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Pit stop: baixa de 1 jogo de pneu + marca a volta, em uma transação (409 e ROLLBACK se não houver pneu)")
    public PitStopResponse pitStop(@PathVariable Long id, @Valid @RequestBody PitStopRequest dados) {
        return pitStops.registrar(id, dados);
    }

    @GetMapping("/corridas/{id}/analise")
    @Operation(summary = "Análise de performance: melhor volta, volta ideal, consistência e degradação por composto")
    public Map<String, Object> analise(@PathVariable Long id) {
        return analise.analisar(id);
    }

    @GetMapping("/compostos")
    @Operation(summary = "Compostos de pneu disponíveis")
    public List<Map<String, Object>> compostos() {
        return engenharia.listarCompostos();
    }
}
