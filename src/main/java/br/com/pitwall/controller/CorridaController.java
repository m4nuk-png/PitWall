package br.com.pitwall.controller;

import br.com.pitwall.dto.Pagina;
import br.com.pitwall.model.Corrida;
import br.com.pitwall.repository.CorridaRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.ExampleMatcher;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/corridas")
@Tag(name = "Corridas")
public class CorridaController extends CrudController<Corrida> {

    public CorridaController(CorridaRepository repository) {
        super(repository, "Corrida %d não encontrada");
    }

    @GetMapping
    @Operation(summary = "Lista corridas (filtros: temporada, status, circuitoId)")
    public Pagina<Corrida> listar(@RequestParam(required = false) Integer temporada,
                                  @RequestParam(required = false) String status,
                                  @RequestParam(required = false) Long circuitoId,
                                  @RequestParam(defaultValue = "1") int pagina,
                                  @RequestParam(defaultValue = "10") int tamanho,
                                  @RequestParam(defaultValue = "dataCorrida") String ordenarPor,
                                  @RequestParam(defaultValue = "asc") String direcao) {
        Corrida filtro = new Corrida();
        filtro.setTemporada(temporada);
        filtro.setStatus(status);
        filtro.setCircuitoId(circuitoId);
        return listar(filtro, ExampleMatcher.matching(), pagina, tamanho, ordenarPor, direcao);
    }
}
