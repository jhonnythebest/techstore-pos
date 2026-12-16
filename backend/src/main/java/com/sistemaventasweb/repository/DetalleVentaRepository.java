package com.sistemaventasweb.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.sistemaventasweb.model.DetalleVenta;

@Repository
public interface DetalleVentaRepository extends JpaRepository<DetalleVenta, Long> {
	List<DetalleVenta> findByVentaIdVenta(Long idVenta);

	@Query("SELECT d.producto.nombre, SUM(d.cantidad) as total FROM DetalleVenta d GROUP BY d.producto.nombre ORDER BY total DESC")
	List<Object[]> findTopProductos(org.springframework.data.domain.Pageable pageable);
	
	@Query("SELECT COALESCE(SUM(d.cantidad),0) FROM DetalleVenta d")
	Long totalProductosVendidos();
}
