package br.com.pitwall.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.time.Instant;

/** Tabela usuario: quem acessa a API. Perfis: ADMIN ou ENGENHEIRO. */
@Entity
@Table(name = "usuario")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nome;
    private String email;

    @JsonIgnore // o hash da senha nunca sai na resposta
    @Column(name = "senha_hash")
    private String senhaHash;

    private String perfil;

    @Column(name = "criado_em")
    private Instant criadoEm = Instant.now();

    public Usuario() {}

    public Usuario(String nome, String email, String senhaHash, String perfil) {
        this.nome = nome;
        this.email = email;
        this.senhaHash = senhaHash;
        this.perfil = perfil;
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public String getEmail() { return email; }
    public String getSenhaHash() { return senhaHash; }
    public String getPerfil() { return perfil; }
    public Instant getCriadoEm() { return criadoEm; }
}
