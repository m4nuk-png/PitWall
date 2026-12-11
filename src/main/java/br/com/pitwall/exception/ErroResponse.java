package br.com.pitwall.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;

/** Formato único de todas as respostas de erro da API. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErroResponse(
        int status,
        String erro,
        String mensagem,
        String caminho,
        Instant timestamp,
        List<CampoInvalido> detalhes) {

    public record CampoInvalido(String campo, String mensagem) {}
}
