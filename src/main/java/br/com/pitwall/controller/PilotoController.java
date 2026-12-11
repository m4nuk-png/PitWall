package br.com.pitwall.controller;

import br.com.pitwall.dto.Pagina;
import br.com.pitwall.model.Piloto;
import br.com.pitwall.repository.PilotoRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/pilotos")
@Tag(name = "Pilotos")
public class PilotoController extends CrudController<Piloto> {

    public PilotoController(PilotoRepository repository) {
        super(repository, "Piloto %d não encontrado");
    }

    @GetMapping
    @Operation(summary = "Lista pilotos (filtros: equipeId, nacionalidade, nome)")
    public Pagina<Piloto> listar(@RequestParam(required = false) Long equipeId,
                                 @RequestParam(required = false) String nacionalidade,
                                 @RequestParam(required = false) String nome,
                                 @RequestParam(defaultValue = "1") int pagina,
                                 @RequestParam(defaultValue = "10") int tamanho,
                                 @RequestParam(defaultValue = "numero") String ordenarPor,
                                 @RequestParam(defaultValue = "asc") String direcao) {
        Piloto filtro = new Piloto();
        filtro.setEquipeId(equipeId);
        filtro.setNacionalidade(nacionalidade);
        filtro.setNome(nome);
        return listar(filtro, buscaParcial(), pagina, tamanho, ordenarPor, direcao);
    }
}
