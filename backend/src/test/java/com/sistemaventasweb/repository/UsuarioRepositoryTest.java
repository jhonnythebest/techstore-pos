package com.sistemaventasweb.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.sistemaventasweb.model.Usuario;

/*
 * UsuarioRepositoryTest (S8) — insert, update, delete fisico (deleteById),
 * delete logico (activo = false) + listado de activos, y persistencia del
 * hash BCrypt (S6: la columna clave siempre guarda $2...).
 */
@DataJpaTest
class UsuarioRepositoryTest {

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private TestEntityManager em;

	private final PasswordEncoder encoder = new BCryptPasswordEncoder();

	private Usuario usuario(String correo, String clave) {
		return Usuario.builder().nombres("Nombres").apellidos("Apellidos").correo(correo)
				.clave(encoder.encode(clave)).build();
	}

	@Test
	void insertarUsuario_generaIdYQuedaActivo() {
		Usuario guardado = usuarioRepository.save(usuario("cajero@techstore.com", "Clave123"));

		assertThat(guardado.getIdUsuario()).isNotNull();
		assertThat(guardado.getActivo()).isTrue();
	}

	@Test
	void insertarUsuario_persisteLaClaveCifradaConBCrypt() {
		Usuario guardado = usuarioRepository.saveAndFlush(usuario("seguridad@techstore.com", "Clave123"));
		em.clear();

		Usuario recargado = usuarioRepository.findById(guardado.getIdUsuario()).orElseThrow();

		assertThat(recargado.getClave()).startsWith("$2");
		assertThat(encoder.matches("Clave123", recargado.getClave())).isTrue();
	}

	@Test
	void findByCorreo_encuentraPorCorreoExacto() {
		usuarioRepository.save(usuario("busqueda@techstore.com", "Clave123"));

		assertThat(usuarioRepository.findByCorreo("busqueda@techstore.com")).isPresent();
		assertThat(usuarioRepository.findByCorreo("nadie@techstore.com")).isEmpty();
	}

	@Test
	void actualizarUsuario_persisteElCambio() {
		Usuario u = usuarioRepository.save(usuario("editar@techstore.com", "Clave123"));
		u.setNombres("Carlos");
		u.setApellidos("Diaz");
		usuarioRepository.saveAndFlush(u);
		em.clear();

		Usuario recargado = usuarioRepository.findById(u.getIdUsuario()).orElseThrow();

		assertThat(recargado.getNombres()).isEqualTo("Carlos");
		assertThat(recargado.getApellidos()).isEqualTo("Diaz");
	}

	@Test
	void eliminarUsuarioDeleteById_loQuitaDeLaBaseDeDatos() {
		Usuario u = usuarioRepository.save(usuario("borrar@techstore.com", "Clave123"));

		usuarioRepository.deleteById(u.getIdUsuario());
		usuarioRepository.flush();

		assertThat(usuarioRepository.findById(u.getIdUsuario())).isEmpty();
	}

	@Test
	void eliminarUsuarioLogico_loOcultaDelListadoDeActivos() {
		usuarioRepository.save(usuario("activo@techstore.com", "Clave123"));
		Usuario baja = usuarioRepository.save(usuario("baja@techstore.com", "Clave123"));
		baja.setActivo(false);
		usuarioRepository.saveAndFlush(baja);
		em.clear();

		List<Usuario> activos = usuarioRepository.findByActivoTrue();

		assertThat(activos).extracting(Usuario::getCorreo).contains("activo@techstore.com")
				.doesNotContain("baja@techstore.com");
	}

	@Test
	void listarUsuarios_findAllDevuelveActivosEInactivos() {
		usuarioRepository.save(usuario("lista1@techstore.com", "Clave123"));
		Usuario baja = usuarioRepository.save(usuario("lista2@techstore.com", "Clave123"));
		baja.setActivo(false);
		usuarioRepository.saveAndFlush(baja);

		List<Usuario> todos = usuarioRepository.findAll();

		assertThat(todos).extracting(Usuario::getCorreo).contains("lista1@techstore.com", "lista2@techstore.com");
	}
}
