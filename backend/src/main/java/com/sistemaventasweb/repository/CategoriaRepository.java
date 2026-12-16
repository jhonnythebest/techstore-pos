package com.sistemaventasweb.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sistemaventasweb.model.Categoria;

@Repository
public interface CategoriaRepository extends JpaRepository<Categoria, Long> {
	List<Categoria> findByActivoTrue();
	boolean existsByDescripcionIgnoreCaseAndActivoTrue(String descripcion);

	boolean existsByDescripcionIgnoreCaseAndActivoTrueAndIdCategoriaNot(
			String descripcion, Long idCategoria);
}
