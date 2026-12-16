package com.sistemaventasweb.security;

import java.io.Serializable;
import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.sistemaventasweb.model.Usuario;

/**
 * Principal de Spring Security que envuelve la entidad Usuario.
 *
 * - Authorities: ROLE_&lt;ROL_DESCRIPCION&gt; (ej. ROLE_ADMINISTRADOR), el formato
 *   que esperan hasRole(...) en SecurityConfig.
 * - isEnabled() refleja el soft-delete (activo = false): un usuario
 *   desactivado no puede iniciar sesion ni seguir usando un JWT anterior.
 */
public class UsuarioPrincipal implements UserDetails, Serializable {

	private static final long serialVersionUID = 1L;

	private final transient Usuario usuario;
	private final List<GrantedAuthority> authorities;

	private UsuarioPrincipal(Usuario usuario, List<GrantedAuthority> authorities) {
		this.usuario = usuario;
		this.authorities = authorities;
	}

	public static UsuarioPrincipal from(Usuario usuario) {
		String rol = usuario.getRol() != null && usuario.getRol().getDescripcion() != null
				? usuario.getRol().getDescripcion().trim().toUpperCase().replace(' ', '_')
				: "USUARIO";
		return new UsuarioPrincipal(usuario, List.of(new SimpleGrantedAuthority("ROLE_" + rol)));
	}

	/** La entidad envuelta (detached: se cargo dentro de la peticion). */
	public Usuario getUsuario() {
		return usuario;
	}

	@Override
	public Collection<? extends GrantedAuthority> getAuthorities() {
		return authorities;
	}

	@Override
	public String getPassword() {
		return usuario.getClave();
	}

	@Override
	public String getUsername() {
		return usuario.getCorreo();
	}

	@Override
	public boolean isAccountNonExpired() {
		return true;
	}

	@Override
	public boolean isAccountNonLocked() {
		return true;
	}

	@Override
	public boolean isCredentialsNonExpired() {
		return true;
	}

	@Override
	public boolean isEnabled() {
		return !Boolean.FALSE.equals(usuario.getActivo());
	}
}
