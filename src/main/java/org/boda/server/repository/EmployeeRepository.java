package org.boda.server.repository;

import org.boda.server.model.EmployeeDataModel;
import org.boda.server.model.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

// EmployeeRepository.java
@Repository
public interface EmployeeRepository extends JpaRepository<EmployeeDataModel, Long> {
    Optional<EmployeeDataModel> findByEmail(String email);
    boolean existsByEmail(String email);

    boolean existsByRole(Role role);
    List<EmployeeDataModel> findByRole(Role role);
}