package com.sistemaventasweb.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.sistemaventasweb.model.Producto;

import jakarta.persistence.LockModeType;

/*
 * ProductoRepository — Acceso a datos de productos.
 *
 * Spring Data JPA genera la implementacion automaticamente a partir
 * del nombre de los metodos o de las queries @Query.
 */
@Repository
public interface ProductoRepository extends JpaRepository<Producto, Long> {

	/** Retorna solo productos activos (no dados de baja) */
	List<Producto> findByActivoTrue();

	/** Retorna solo productos activos, paginados (GET /api/productos/page, S7) */
	Page<Producto> findByActivoTrue(Pageable pageable);

	/** Busca productos de una categoria especifica */
	List<Producto> findByCategoriaIdCategoria(Long idCategoria);

	/** Busca por codigo O nombre (sin filtrar activos) — usado en reportes */
	List<Producto> findByCodigoContainingIgnoreCaseOrNombreContainingIgnoreCase(String codigo, String nombre);

	/*
	 * BUSQUEDA PARA EL POS — Busca por codigo, nombre O CATEGORIA.
	 *
	 * ¿Por que buscar por categoria?
	 * Porque el cajero no siempre sabe el nombre exacto del producto.
	 * Si escribe "laptop" quiere ver TODAS las laptops (HP, Lenovo, ASUS, Dell).
	 * Si escribe "mouse" quiere ver TODOS los mice (Logitech, Redragon, etc.).
	 * Si escribe "monitor" quiere ver TODOS los monitores.
	 *
	 * La query busca en 3 campos:
	 *   1. codigo del producto (ej: LAP001)
	 *   2. nombre del producto (ej: "Laptop HP 15-fd0003la")
	 *   3. nombre de la categoria (ej: "Laptops", "Monitores", "Perifericos")
	 *
	 * Ejemplo: buscar "laptop"
	 *   - "Laptop HP" matchea por nombre ✓
	 *   - "Laptop Lenovo" matchea por nombre ✓
	 *   - "ASUS Vivobook" matchea por categoria "Laptops" ✓
	 *
	 * LEFT JOIN categoria: incluye productos sin categoria asignada.
	 * LOWER(): busqueda sin importar mayusculas/minusculas.
	 */
	@Query("SELECT p FROM Producto p LEFT JOIN p.categoria c " +
	       "WHERE p.activo = true " +
	       "AND (LOWER(p.codigo) LIKE LOWER(CONCAT('%', :q, '%')) " +
	       "  OR LOWER(p.nombre) LIKE LOWER(CONCAT('%', :q, '%')) " +
	       "  OR LOWER(c.descripcion) LIKE LOWER(CONCAT('%', :q, '%')))")
	Page<Producto> buscarActivos(@Param("q") String query, Pageable pageable);

	/*
	 * findByIdForUpdate — Bloqueo pesimista para venta concurrente.
	 *
	 * @Lock(PESSIMISTIC_WRITE) bloquea la fila en la BD hasta que
	 * termine la transaccion. Evita que dos vendedores vendan el
	 * ultimo producto al mismo tiempo.
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT p FROM Producto p WHERE p.idProducto = :id")
	Optional<Producto> findByIdForUpdate(@Param("id") Long id);
	
	@Query("SELECT p FROM Producto p WHERE p.activo = true AND p.stock <= p.stockMinimo ORDER BY p.stock ASC")
	List<Producto> productosStockBajo();

	/** Validaciones de codigo unico (incluye productos dados de baja: la columna es UNIQUE en BD) */
	boolean existsByCodigo(String codigo);

	boolean existsByCodigoAndIdProductoNot(String codigo, Long idProducto);
}
