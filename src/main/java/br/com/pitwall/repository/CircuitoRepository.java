package br.com.pitwall.repository;

import br.com.pitwall.model.Circuito;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acesso à tabela circuito (CRUD, paginação e filtros prontos do Spring Data). */
public interface CircuitoRepository extends JpaRepository<Circuito, Long> {
}
