package br.com.pitwall.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

/** Tabela piloto: pertence a uma equipe (FK equipe_id); sigla e número são únicos. */
@Entity
@Table(name = "piloto")
public class Piloto implements Entidade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Long id;

    @NotNull(message = "Campo obrigatório") @Positive
    @Column(name = "equipe_id")
    private Long equipeId;

    @NotBlank(message = "Campo obrigatório") @Size(max = 80)
    private String nome;

    @NotNull(message = "Campo obrigatório")
    @Pattern(regexp = "^[A-Z]{3}$", message = "A sigla deve ter 3 letras maiúsculas")
    private String sigla;

    @NotNull(message = "Campo obrigatório")
    @Min(value = 1, message = "O número deve estar entre 1 e 99")
    @Max(value = 99, message = "O número deve estar entre 1 e 99")
    private Integer numero;

    @NotBlank(message = "Campo obrigatório") @Size(max = 60)
    private String nacionalidade;

    @NotNull(message = "Campo obrigatório") @Past(message = "A data de nascimento deve estar no passado")
    @Column(name = "data_nascimento")
    private LocalDate dataNascimento;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getEquipeId() { return equipeId; }
    public void setEquipeId(Long equipeId) { this.equipeId = equipeId; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getSigla() { return sigla; }
    public void setSigla(String sigla) { this.sigla = sigla; }
    public Integer getNumero() { return numero; }
    public void setNumero(Integer numero) { this.numero = numero; }
    public String getNacionalidade() { return nacionalidade; }
    public void setNacionalidade(String nacionalidade) { this.nacionalidade = nacionalidade; }
    public LocalDate getDataNascimento() { return dataNascimento; }
    public void setDataNascimento(LocalDate dataNascimento) { this.dataNascimento = dataNascimento; }
}
