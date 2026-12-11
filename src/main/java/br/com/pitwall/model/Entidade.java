package br.com.pitwall.model;

/** Contrato comum das entidades com chave primária "id" (usado pelo CrudController). */
public interface Entidade {
    Long getId();
    void setId(Long id);
}
