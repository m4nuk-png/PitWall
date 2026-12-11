package br.com.pitwall.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

/** Tabela corrida: etapa de uma temporada, disputada em um circuito (FK circuito_id). */
@Entity
@Table(name = "corrida")
public class Corrida implements Entidade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Long id;

    @NotNull(message = "Campo obrigatório") @Positive
    @Column(name = "circuito_id")
    private Long circuitoId;

    @NotBlank(message = "Campo obrigatório") @Size(max = 100)
    private String nome;

    @NotNull(message = "Campo obrigatório") @Min(1950) @Max(2100)
    private Integer temporada;

    @NotNull(message = "Campo obrigatório") @Positive(message = "Deve ser maior que zero")
    private Integer rodada;

    @NotNull(message = "Campo obrigatório")
    @Column(name = "data_corrida")
    private LocalDate dataCorrida;

    @NotNull(message = "Campo obrigatório") @Positive(message = "Deve ser maior que zero")
    @Column(name = "total_voltas")
    private Integer totalVoltas;

    @Pattern(regexp = "AGENDADA|EM_ANDAMENTO|FINALIZADA", message = "Use AGENDADA, EM_ANDAMENTO ou FINALIZADA")
    private String status;

    @PrePersist
    void statusPadrao() {
        if (status == null) status = "AGENDADA";
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getCircuitoId() { return circuitoId; }
    public void setCircuitoId(Long circuitoId) { this.circuitoId = circuitoId; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public Integer getTemporada() { return temporada; }
    public void setTemporada(Integer temporada) { this.temporada = temporada; }
    public Integer getRodada() { return rodada; }
    public void setRodada(Integer rodada) { this.rodada = rodada; }
    public LocalDate getDataCorrida() { return dataCorrida; }
    public void setDataCorrida(LocalDate dataCorrida) { this.dataCorrida = dataCorrida; }
    public Integer getTotalVoltas() { return totalVoltas; }
    public void setTotalVoltas(Integer totalVoltas) { this.totalVoltas = totalVoltas; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
