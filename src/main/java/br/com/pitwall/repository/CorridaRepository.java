package br.com.pitwall.repository;

import br.com.pitwall.model.Corrida;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acesso à tabela corrida (CRUD, paginação e filtros prontos do Spring Data). */
public interface CorridaRepository extends JpaRepository<Corrida, Long> {
}
