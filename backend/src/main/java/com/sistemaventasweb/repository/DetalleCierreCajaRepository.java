package com.sistemaventasweb.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sistemaventasweb.model.DetalleCierreCaja;

@Repository
public interface DetalleCierreCajaRepository extends JpaRepository<DetalleCierreCaja, Long> {
	List<DetalleCierreCaja> findByCierreCajaIdCierre(Long idCierre);
}
