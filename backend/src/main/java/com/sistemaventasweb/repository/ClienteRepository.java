package com.sistemaventasweb.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sistemaventasweb.model.Cliente;

/*
 * ClienteRepository
 *
 * Maneja consultas de clientes:
 * - listado de activos
 * - búsqueda por DNI/RUC
 * - búsqueda por nombre
 */
@Repository
public interface ClienteRepository extends JpaRepository<Cliente, Long> {

	/*
	 * Retorna solo clientes activos.
	 */
	List<Cliente> findByActivoTrue();

	/*
	 * Busca cliente por documento exacto.
	 * Ej:
	 * DNI 12345678
	 */
	Optional<Cliente> findByNumeroDocumento(String numeroDocumento);

	/*
	 * Busca por nombre parcial.
	 * Ej: "juan" -> Juan Perez
	 */
	List<Cliente> findByNombreContainingIgnoreCaseAndActivoTrue(String nombre);

	/*
	 * Busca por documento parcial.
	 * Ej: "123" -> 12345678
	 */
	List<Cliente> findByNumeroDocumentoContainingAndActivoTrue(String numeroDocumento);

	/*
	 * Búsqueda global para POS.
	 * Permite buscar por nombre o documento.
	 */
	List<Cliente> findByNombreContainingIgnoreCaseOrNumeroDocumentoContaining(
			String nombre,
			String numeroDocumento);

	/** Validaciones de documento unico (la columna es UNIQUE en BD) */
	boolean existsByNumeroDocumento(String numeroDocumento);

	boolean existsByNumeroDocumentoAndIdClienteNot(String numeroDocumento, Long idCliente);
}
