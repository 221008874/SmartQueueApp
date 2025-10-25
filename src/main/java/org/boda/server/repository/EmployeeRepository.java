package org.boda.server.repository;

import org.boda.server.model.EmployeeDataModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

// EmployeeRepository.java
@Repository
public interface EmployeeRepository extends JpaRepository<EmployeeDataModel, Long> {
    Optional<EmployeeDataModel> findByEmail(String email);
    boolean existsByEmail(String email);

}