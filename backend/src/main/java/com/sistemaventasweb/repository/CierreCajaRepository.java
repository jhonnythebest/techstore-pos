package com.sistemaventasweb.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sistemaventasweb.model.CierreCaja;

@Repository
public interface CierreCajaRepository extends JpaRepository<CierreCaja, Long> {

	Optional<CierreCaja> findByEstado(String estado);

	List<CierreCaja> findByFechaCierreBetweenOrderByFechaCierreDesc(LocalDateTime inicio, LocalDateTime fin);

	List<CierreCaja> findByUsuarioIdUsuarioAndEstado(Long idUsuario, String estado);

	/** Historial de cierres de un usuario (vendedor ve solo los suyos). */
	List<CierreCaja> findByUsuarioIdUsuarioOrderByFechaAperturaDesc(Long idUsuario);

	/** Turno ABIERTO mas reciente del usuario (regla: no se vende sin caja abierta). */
	Optional<CierreCaja> findFirstByUsuarioIdUsuarioAndEstadoOrderByFechaAperturaDesc(Long idUsuario, String estado);
}
