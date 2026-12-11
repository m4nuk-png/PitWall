package br.com.pitwall.controller;

import br.com.pitwall.dto.Pagina;
import br.com.pitwall.exception.ApiException;
import br.com.pitwall.model.Entidade;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.ExampleMatcher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

/**
 * Base dos CRUDs de cadastro. Cada controller (Equipe, Piloto, Circuito, Corrida)
 * herda daqui buscar, criar, atualizar e excluir, e define só a sua listagem com filtros.
 *
 * Perfis: leitura para qualquer usuário autenticado; escrita e exclusão só para ADMIN.
 */
public abstract class CrudController<T extends Entidade> {

    protected final JpaRepository<T, Long> repository;
    private final String mensagemNaoEncontrado; // ex.: "Equipe %d não encontrada"

    protected CrudController(JpaRepository<T, Long> repository, String mensagemNaoEncontrado) {
        this.repository = repository;
        this.mensagemNaoEncontrado = mensagemNaoEncontrado;
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca por id")
    public T buscar(@PathVariable Long id) {
        return repository.findById(id).orElseThrow(() -> naoEncontrado(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Cria (ADMIN)")
    public ResponseEntity<T> criar(@Valid @RequestBody T dados) {
        dados.setId(null);
        T salvo = repository.saveAndFlush(dados);
        return ResponseEntity.created(URI.create(salvo.getId().toString())).body(salvo);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Atualiza todos os campos (ADMIN)")
    public T atualizar(@PathVariable Long id, @Valid @RequestBody T dados) {
        if (!repository.existsById(id)) throw naoEncontrado(id);
        dados.setId(id);
        return repository.saveAndFlush(dados);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Exclui (ADMIN)")
    public void excluir(@PathVariable Long id) {
        if (!repository.existsById(id)) throw naoEncontrado(id);
        repository.deleteById(id);
        repository.flush(); // força o DELETE agora para a FK responder 409 se houver vínculos
    }

    /** Lista com paginação, ordenação e filtros "por exemplo" (campos nulos são ignorados). */
    protected Pagina<T> listar(T filtro, ExampleMatcher matcher, int pagina, int tamanho, String ordenarPor, String direcao) {
        if (pagina < 1) throw ApiException.requisicaoInvalida("'pagina' deve ser maior ou igual a 1");
        if (tamanho < 1 || tamanho > 100) throw ApiException.requisicaoInvalida("'tamanho' deve estar entre 1 e 100");
        Sort.Direction sentido = "desc".equalsIgnoreCase(direcao) ? Sort.Direction.DESC : Sort.Direction.ASC;
        PageRequest page = PageRequest.of(pagina - 1, tamanho, Sort.by(sentido, ordenarPor).and(Sort.by("id")));
        return Pagina.de(repository.findAll(Example.of(filtro, matcher), page));
    }

    /** Textos com busca parcial e sem diferenciar maiúsculas. */
    protected static ExampleMatcher buscaParcial() {
        return ExampleMatcher.matching().withIgnoreCase().withStringMatcher(ExampleMatcher.StringMatcher.CONTAINING);
    }

    private ApiException naoEncontrado(Long id) {
        return ApiException.naoEncontrado(String.format(mensagemNaoEncontrado, id));
    }
}
