package br.com.pitwall.repository;

import br.com.pitwall.model.Equipe;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acesso à tabela equipe (CRUD, paginação e filtros prontos do Spring Data). */
public interface EquipeRepository extends JpaRepository<Equipe, Long> {
}
