package com.sistemaventasweb.service;

import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sistemaventasweb.dto.UsuarioRequest;
import com.sistemaventasweb.dto.response.RolResponse;
import com.sistemaventasweb.dto.response.UsuarioResponse;
import com.sistemaventasweb.exception.BadRequestException;
import com.sistemaventasweb.exception.BusinessConflictException;
import com.sistemaventasweb.exception.ResourceNotFoundException;
import com.sistemaventasweb.model.Rol;
import com.sistemaventasweb.model.Usuario;
import com.sistemaventasweb.repository.RolRepository;
import com.sistemaventasweb.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;

/*
 * UsuarioService (S4/S6) — logica de negocio de usuarios. La clave SIEMPRE se
 * guarda cifrada con BCryptPasswordEncoder y nunca viaja en las respuestas
 * (UsuarioResponse no la incluye). Implementa IUsuarioService.
 */
@Service
@RequiredArgsConstructor
public class UsuarioService implements IUsuarioService {

	private final UsuarioRepository usuarioRepository;
	private final RolRepository rolRepository;
	private final PasswordEncoder passwordEncoder;

	/** Todos los usuarios: el listado muestra el estado activo/inactivo. */
	@Override
	@Transactional(readOnly = true)
	public List<UsuarioResponse> listar() {
		return usuarioRepository.findAll().stream().map(UsuarioResponse::from).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public List<RolResponse> listarRoles() {
		return rolRepository.findAll().stream().map(RolResponse::from).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public UsuarioResponse obtenerPorId(Long id) {
		return UsuarioResponse.from(buscarActivo(id));
	}

	@Override
	@Transactional
	public UsuarioResponse crear(UsuarioRequest request) {
		String correo = request.correo().trim().toLowerCase();
		if (usuarioRepository.findByCorreo(correo).isPresent()) {
			throw new BusinessConflictException("Ya existe un usuario con ese correo");
		}
		if (request.clave() == null || request.clave().isBlank()) {
			throw new BadRequestException("La clave es obligatoria");
		}
		Rol rol = buscarRol(request.idRol());

		Usuario usuario = Usuario.builder()
				.nombres(request.nombres().trim())
				.apellidos(request.apellidos().trim())
				.correo(correo)
				.clave(passwordEncoder.encode(request.clave()))
				.rol(rol)
				.activo(true)
				.build();
		return UsuarioResponse.from(usuarioRepository.save(usuario));
	}

	@Override
	@Transactional
	public UsuarioResponse actualizar(Long id, UsuarioRequest request) {
		Usuario usuario = usuarioRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));

		String correo = request.correo().trim().toLowerCase();
		usuarioRepository.findByCorreo(correo).ifPresent(otro -> {
			if (!otro.getIdUsuario().equals(id)) {
				throw new BusinessConflictException("Ya existe otro usuario con ese correo");
			}
		});

		Rol rol = buscarRol(request.idRol());

		usuario.setNombres(request.nombres().trim());
		usuario.setApellidos(request.apellidos().trim());
		usuario.setCorreo(correo);
		usuario.setRol(rol);
		if (request.clave() != null && !request.clave().isBlank()) {
			usuario.setClave(passwordEncoder.encode(request.clave()));
		}
		return UsuarioResponse.from(usuarioRepository.save(usuario));
	}

	@Override
	@Transactional
	public void desactivar(Long id, String correoActual) {
		Usuario usuario = usuarioRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));

		if (usuario.getCorreo().equalsIgnoreCase(correoActual)) {
			throw new BadRequestException("No puedes desactivar tu propio usuario");
		}
		usuario.setActivo(false);
		usuarioRepository.save(usuario);
	}

	private Rol buscarRol(Long idRol) {
		return rolRepository.findById(idRol)
				.orElseThrow(() -> new BadRequestException("Rol no encontrado"));
	}

	private Usuario buscarActivo(Long id) {
		return usuarioRepository.findById(id).filter(u -> !Boolean.FALSE.equals(u.getActivo()))
				.orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
	}
}
