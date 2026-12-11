package br.com.pitwall.repository;

import br.com.pitwall.model.Piloto;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acesso à tabela piloto (CRUD, paginação e filtros prontos do Spring Data). */
public interface PilotoRepository extends JpaRepository<Piloto, Long> {
}
