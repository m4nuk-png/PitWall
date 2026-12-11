package br.com.pitwall.controller;

import br.com.pitwall.dto.Pagina;
import br.com.pitwall.model.Circuito;
import br.com.pitwall.repository.CircuitoRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/circuitos")
@Tag(name = "Circuitos")
public class CircuitoController extends CrudController<Circuito> {

    public CircuitoController(CircuitoRepository repository) {
        super(repository, "Circuito %d não encontrado");
    }

    @GetMapping
    @Operation(summary = "Lista circuitos (filtro: pais)")
    public Pagina<Circuito> listar(@RequestParam(required = false) String pais,
                                   @RequestParam(defaultValue = "1") int pagina,
                                   @RequestParam(defaultValue = "10") int tamanho,
                                   @RequestParam(defaultValue = "nome") String ordenarPor,
                                   @RequestParam(defaultValue = "asc") String direcao) {
        Circuito filtro = new Circuito();
        filtro.setPais(pais);
        return listar(filtro, buscaParcial(), pagina, tamanho, ordenarPor, direcao);
    }
}
