package br.com.pitwall.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/** Resposta paginada padrão: conteúdo + metadados da página. */
public record Pagina<T>(List<T> conteudo, int pagina, int tamanho, long totalElementos, int totalPaginas) {

    public static <T> Pagina<T> de(Page<T> page) {
        return new Pagina<>(page.getContent(), page.getNumber() + 1, page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}
