package com.sistemaventasweb.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.sistemaventasweb.model.Venta;

@Repository
public interface VentaRepository extends JpaRepository<Venta, Long> {
	List<Venta> findByFechaRegistroBetween(LocalDateTime inicio, LocalDateTime fin);

	/** Ventas de un turno de caja concreto (regla: cada venta guarda su id_cierre). */
	List<Venta> findByCierreCajaIdCierre(Long idCierre);

	List<Venta> findByClienteNombreContaining(String nombre);

	@Query("SELECT COUNT(v) FROM Venta v WHERE v.fechaRegistro >= :inicio")
	long countVentasDesde(@Param("inicio") LocalDateTime inicio);

	@Query("SELECT COALESCE(SUM(v.total), 0) FROM Venta v WHERE v.fechaRegistro >= :inicio")
	java.math.BigDecimal sumTotalDesde(@Param("inicio") LocalDateTime inicio);

	@Query("SELECT v FROM Venta v ORDER BY v.fechaRegistro DESC")
	List<Venta> findTop5ByOrderByFechaRegistroDesc(org.springframework.data.domain.Pageable pageable);
}
