package br.com.pitwall.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.util.List;

/** Objetos de entrada das rotas de engenharia (grid, voltas e pit stops). */
public final class EngenhariaDto {

    private EngenhariaDto() {}

    public record ParticipacaoRequest(
            @NotNull(message = "Campo obrigatório") @Positive Long pilotoId,
            @NotNull(message = "Campo obrigatório") @Positive Integer posicaoLargada,
            @Valid List<PneuInicial> pneus) {}

    public record PneuInicial(
            @NotNull(message = "Campo obrigatório") @Positive Integer compostoId,
            @NotNull(message = "Campo obrigatório") @Min(0) @Max(20) Integer jogos) {}

    public record VoltaRequest(
            @NotNull(message = "Campo obrigatório") @Positive Long pilotoId,
            @NotNull(message = "Campo obrigatório") @Positive Integer numero,
            @NotNull(message = "Campo obrigatório") @Positive(message = "Deve ser maior que zero") Integer setor1Ms,
            @NotNull(message = "Campo obrigatório") @Positive(message = "Deve ser maior que zero") Integer setor2Ms,
            @NotNull(message = "Campo obrigatório") @Positive(message = "Deve ser maior que zero") Integer setor3Ms,
            @NotNull(message = "Campo obrigatório") @Positive Integer compostoId,
            @PositiveOrZero Integer idadePneu) {}

    public record PitStopRequest(
            @NotNull(message = "Campo obrigatório") @Positive Long pilotoId,
            @NotNull(message = "Campo obrigatório") @Positive Integer volta,
            @NotNull(message = "Campo obrigatório") @Positive Integer compostoId) {}

    public record PitStopResponse(Long corridaId, Long pilotoId, Integer volta, String compostoMontado, Integer jogosRestantes) {}
}
