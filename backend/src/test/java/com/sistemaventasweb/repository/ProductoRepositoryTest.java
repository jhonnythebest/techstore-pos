package com.sistemaventasweb.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import com.sistemaventasweb.model.Categoria;
import com.sistemaventasweb.model.Producto;

@DataJpaTest
class ProductoRepositoryTest {

	@Autowired
	private ProductoRepository productoRepository;

	@Autowired
	private CategoriaRepository categoriaRepository;

	@Autowired
	private TestEntityManager em;

	private Categoria categoria;

	@BeforeEach
	void preparar() {
		categoria = categoriaRepository.save(Categoria.builder().descripcion("Laptops").build());
	}

	private Producto nuevoProducto(String codigo, String nombre, int stock) {
		return Producto.builder().codigo(codigo).nombre(nombre).descripcion("Producto de prueba")
				.precioCompra(new BigDecimal("2000.00")).precio(new BigDecimal("2500.00")).stock(stock).stockMinimo(5)
				.categoria(categoria).build();
	}

	@Test
	void insertarProducto_generaIdYVersion() {
		Producto guardado = productoRepository.saveAndFlush(nuevoProducto("LAP001", "Laptop HP", 10));

		assertThat(guardado.getIdProducto()).isNotNull();
		assertThat(guardado.getVersion()).isNotNull();
		assertThat(guardado.getActivo()).isTrue();
	}

	@Test
	void actualizarProducto_persistePrecioYStock() {
		Producto p = productoRepository.saveAndFlush(nuevoProducto("LAP002", "Laptop Lenovo", 10));
		p.setPrecio(new BigDecimal("2300.00"));
		p.setStock(7);
		productoRepository.saveAndFlush(p);
		em.clear();

		Producto recargado = productoRepository.findById(p.getIdProducto()).orElseThrow();
		assertThat(recargado.getPrecio()).isEqualByComparingTo("2300.00");
		assertThat(recargado.getStock()).isEqualTo(7);
	}

	@Test
	void eliminarProducto_laQuitaDeLaBaseDeDatos() {
		Producto p = productoRepository.saveAndFlush(nuevoProducto("LAP003", "Laptop Asus", 4));

		productoRepository.deleteById(p.getIdProducto());
		productoRepository.flush();

		assertThat(productoRepository.findById(p.getIdProducto())).isEmpty();
	}

	@Test
	void listarProductos_soloDevuelveLosActivos() {
		productoRepository.save(nuevoProducto("LAP004", "Laptop Dell", 3));
		Producto baja = nuevoProducto("LAP005", "Laptop vieja", 1);
		baja.setActivo(false);
		productoRepository.save(baja);

		List<Producto> activos = productoRepository.findByActivoTrue();

		assertThat(activos).extracting(Producto::getCodigo).containsExactly("LAP004");
	}

	@Test
	void existePorCodigo_detectaDuplicados() {
		Producto p = productoRepository.save(nuevoProducto("LAP006", "Laptop Acer", 8));

		assertThat(productoRepository.existsByCodigo("LAP006")).isTrue();
		assertThat(productoRepository.existsByCodigoAndIdProductoNot("LAP006", p.getIdProducto())).isFalse();
		assertThat(productoRepository.existsByCodigo("NO-EXISTE")).isFalse();
	}

	@Test
	void eliminarProductoLogico_loOcultaDelListadoDeActivos() {
		productoRepository.save(nuevoProducto("LAP007", "Laptop MSI", 6));
		Producto baja = nuevoProducto("LAP008", "Laptop inactiva", 2);
		baja.setActivo(false);
		productoRepository.saveAndFlush(baja);
		em.clear();

		List<Producto> activos = productoRepository.findByActivoTrue();

		assertThat(activos).extracting(Producto::getCodigo).contains("LAP007").doesNotContain("LAP008");
	}
}
