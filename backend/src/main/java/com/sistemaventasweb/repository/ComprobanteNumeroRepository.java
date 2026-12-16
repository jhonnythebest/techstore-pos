package com.sistemaventasweb.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.sistemaventasweb.model.ComprobanteNumero;

import jakarta.persistence.LockModeType;

@Repository
public interface ComprobanteNumeroRepository extends JpaRepository<ComprobanteNumero, Long> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT c FROM ComprobanteNumero c WHERE c.tipoDocumento = :tipo")
	Optional<ComprobanteNumero> findByTipoDocumentoForUpdate(@Param("tipo") String tipoDocumento);
}
