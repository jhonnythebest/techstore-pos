package com.sistemaventasweb.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import com.sistemaventasweb.model.Categoria;

@DataJpaTest
class CategoriaRepositoryTest {

	@Autowired
	private CategoriaRepository categoriaRepository;

	@Autowired
	private TestEntityManager em;

	@Test
	void insertarCategoria_generaIdYQuedaActiva() {
		Categoria guardada = categoriaRepository.save(Categoria.builder().descripcion("Laptops").build());

		assertThat(guardada.getIdCategoria()).isNotNull();
		assertThat(guardada.getActivo()).isTrue();
	}

	@Test
	void actualizarCategoria_persisteElCambio() {
		Categoria c = categoriaRepository.save(Categoria.builder().descripcion("Monitores").build());
		c.setDescripcion("Monitores 4K");
		categoriaRepository.saveAndFlush(c);
		em.clear();

		Categoria recargada = categoriaRepository.findById(c.getIdCategoria()).orElseThrow();
		assertThat(recargada.getDescripcion()).isEqualTo("Monitores 4K");
	}

	@Test
	void eliminarCategoria_laQuitaDeLaBaseDeDatos() {
		Categoria c = categoriaRepository.save(Categoria.builder().descripcion("Perifericos").build());

		categoriaRepository.deleteById(c.getIdCategoria());
		categoriaRepository.flush();

		assertThat(categoriaRepository.findById(c.getIdCategoria())).isEmpty();
	}

	@Test
	void listarCategorias_soloDevuelveLasActivas() {
		categoriaRepository.save(Categoria.builder().descripcion("Activa").build());
		categoriaRepository.save(Categoria.builder().descripcion("Inactiva").activo(false).build());

		List<Categoria> activas = categoriaRepository.findByActivoTrue();

		assertThat(activas).extracting(Categoria::getDescripcion).containsExactly("Activa");
	}

	@Test
	void existeDescripcionDuplicada_ignoraMayusculas() {
		categoriaRepository.save(Categoria.builder().descripcion("Tablets").build());

		assertThat(categoriaRepository.existsByDescripcionIgnoreCaseAndActivoTrue("tablets")).isTrue();
		assertThat(categoriaRepository.existsByDescripcionIgnoreCaseAndActivoTrue("Celulares")).isFalse();
	}

	@Test
	void eliminarCategoriaLogica_laOcultaDelListadoDeActivos() {
		categoriaRepository.save(Categoria.builder().descripcion("Impresoras").build());
		Categoria baja = categoriaRepository.save(Categoria.builder().descripcion("Escanners").build());
		baja.setActivo(false);
		categoriaRepository.saveAndFlush(baja);
		em.clear();

		List<Categoria> activas = categoriaRepository.findByActivoTrue();

		assertThat(activas).extracting(Categoria::getDescripcion).contains("Impresoras")
				.doesNotContain("Escanners");
	}
}
