package br.com.pitwall.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Tabela equipe: escuderia com sede, chefe e fornecedor de unidade de potência. */
@Entity
@Table(name = "equipe")
public class Equipe implements Entidade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Long id;

    @NotBlank(message = "Campo obrigatório") @Size(max = 80)
    private String nome;

    @NotBlank(message = "Campo obrigatório") @Size(max = 60)
    @Column(name = "pais_sede")
    private String paisSede;

    @NotBlank(message = "Campo obrigatório") @Size(max = 80)
    @Column(name = "chefe_equipe")
    private String chefeEquipe;

    @NotBlank(message = "Campo obrigatório") @Size(max = 60)
    @Column(name = "unidade_potencia")
    private String unidadePotencia;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getPaisSede() { return paisSede; }
    public void setPaisSede(String paisSede) { this.paisSede = paisSede; }
    public String getChefeEquipe() { return chefeEquipe; }
    public void setChefeEquipe(String chefeEquipe) { this.chefeEquipe = chefeEquipe; }
    public String getUnidadePotencia() { return unidadePotencia; }
    public void setUnidadePotencia(String unidadePotencia) { this.unidadePotencia = unidadePotencia; }
}
