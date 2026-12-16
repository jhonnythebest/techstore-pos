package com.sistemaventasweb.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import com.sistemaventasweb.model.Cliente;

@DataJpaTest
class ClienteRepositoryTest {

	@Autowired
	private ClienteRepository clienteRepository;

	@Autowired
	private TestEntityManager em;

	private Cliente cliente(String documento, String nombre) {
		return Cliente.builder().tipoDocumento("DNI").numeroDocumento(documento).nombre(nombre).telefono("999888777")
				.build();
	}

	@Test
	void insertarCliente_generaId() {
		Cliente guardado = clienteRepository.save(cliente("12345678", "Juan Perez"));

		assertThat(guardado.getIdCliente()).isNotNull();
		assertThat(guardado.getActivo()).isTrue();
	}

	@Test
	void actualizarCliente_persisteElCambio() {
		Cliente c = clienteRepository.save(cliente("11111111", "Ana Torres"));
		c.setTelefono("987654321");
		c.setEmail("ana@correo.com");
		clienteRepository.saveAndFlush(c);
		em.clear();

		Cliente recargado = clienteRepository.findById(c.getIdCliente()).orElseThrow();
		assertThat(recargado.getTelefono()).isEqualTo("987654321");
		assertThat(recargado.getEmail()).isEqualTo("ana@correo.com");
	}

	@Test
	void eliminarCliente_loQuitaDeLaBaseDeDatos() {
		Cliente c = clienteRepository.save(cliente("22222222", "Luis Rojas"));

		clienteRepository.deleteById(c.getIdCliente());
		clienteRepository.flush();

		assertThat(clienteRepository.findById(c.getIdCliente())).isEmpty();
	}

	@Test
	void listarClientes_soloDevuelveLosActivos() {
		clienteRepository.save(cliente("33333333", "Activo"));
		Cliente baja = cliente("44444444", "Inactivo");
		baja.setActivo(false);
		clienteRepository.save(baja);

		List<Cliente> activos = clienteRepository.findByActivoTrue();

		assertThat(activos).extracting(Cliente::getNumeroDocumento).containsExactly("33333333");
	}

	@Test
	void existePorDocumento_detectaDuplicados() {
		Cliente c = clienteRepository.save(cliente("55555555", "Rosa Diaz"));

		assertThat(clienteRepository.existsByNumeroDocumento("55555555")).isTrue();
		assertThat(clienteRepository.existsByNumeroDocumentoAndIdClienteNot("55555555", c.getIdCliente())).isFalse();
	}

	@Test
	void eliminarClienteLogico_loOcultaDelListadoDeActivos() {
		clienteRepository.save(cliente("66666666", "Cliente Activo"));
		Cliente baja = clienteRepository.save(cliente("77777777", "Cliente Inactivo"));
		baja.setActivo(false);
		clienteRepository.saveAndFlush(baja);
		em.clear();

		List<Cliente> activos = clienteRepository.findByActivoTrue();

		assertThat(activos).extracting(Cliente::getNumeroDocumento).contains("66666666")
				.doesNotContain("77777777");
	}
}
