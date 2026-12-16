package com.sistemaventasweb.service;

import com.sistemaventasweb.model.Usuario;

/**
 * IAuthService (S4) — autenticacion de usuarios contra la BD con BCrypt.
 */
public interface IAuthService {

	/**
	 * Valida correo y clave.
	 *
	 * @throws org.springframework.security.core.AuthenticationException
	 *             credenciales invalidas o usuario inactivo (401 en la API).
	 */
	Usuario autenticar(String correo, String clave);
}
