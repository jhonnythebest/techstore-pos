package com.sistemaventasweb.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sistemaventasweb.model.Rol;

@Repository
public interface RolRepository extends JpaRepository<Rol, Long> {
}
