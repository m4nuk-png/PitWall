package br.com.pitwall.controller;

import br.com.pitwall.dto.Pagina;
import br.com.pitwall.model.Equipe;
import br.com.pitwall.repository.EquipeRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/equipes")
@Tag(name = "Equipes")
public class EquipeController extends CrudController<Equipe> {

    public EquipeController(EquipeRepository repository) {
        super(repository, "Equipe %d não encontrada");
    }

    @GetMapping
    @Operation(summary = "Lista equipes (filtros: nome, paisSede)")
    public Pagina<Equipe> listar(@RequestParam(required = false) String nome,
                                 @RequestParam(required = false) String paisSede,
                                 @RequestParam(defaultValue = "1") int pagina,
                                 @RequestParam(defaultValue = "10") int tamanho,
                                 @RequestParam(defaultValue = "nome") String ordenarPor,
                                 @RequestParam(defaultValue = "asc") String direcao) {
        Equipe filtro = new Equipe();
        filtro.setNome(nome);
        filtro.setPaisSede(paisSede);
        return listar(filtro, buscaParcial(), pagina, tamanho, ordenarPor, direcao);
    }
}
