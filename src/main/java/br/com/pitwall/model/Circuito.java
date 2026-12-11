package br.com.pitwall.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Tabela circuito: pista com extensão em metros e número de curvas. */
@Entity
@Table(name = "circuito")
public class Circuito implements Entidade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Long id;

    @NotBlank(message = "Campo obrigatório") @Size(max = 80)
    private String nome;

    @NotBlank(message = "Campo obrigatório") @Size(max = 60)
    private String pais;

    @NotBlank(message = "Campo obrigatório") @Size(max = 60)
    private String cidade;

    @NotNull(message = "Campo obrigatório") @Positive(message = "Deve ser maior que zero")
    @Column(name = "extensao_m")
    private Integer extensaoM;

    @NotNull(message = "Campo obrigatório") @Positive(message = "Deve ser maior que zero")
    @Column(name = "numero_curvas")
    private Integer numeroCurvas;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getPais() { return pais; }
    public void setPais(String pais) { this.pais = pais; }
    public String getCidade() { return cidade; }
    public void setCidade(String cidade) { this.cidade = cidade; }
    public Integer getExtensaoM() { return extensaoM; }
    public void setExtensaoM(Integer extensaoM) { this.extensaoM = extensaoM; }
    public Integer getNumeroCurvas() { return numeroCurvas; }
    public void setNumeroCurvas(Integer numeroCurvas) { this.numeroCurvas = numeroCurvas; }
}
