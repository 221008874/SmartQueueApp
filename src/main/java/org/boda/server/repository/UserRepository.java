package org.boda.server.repository;

import org.boda.server.model.userDataModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<userDataModel, Long> {
    Optional<userDataModel> findByResetPasswordToken(String token);
    // Find user by email
    Optional<userDataModel> findByEmail(String email);
    // Add this method
    Optional<userDataModel> findByEmailAndServiceType(String email, String serviceType);
    // Find users by service type
    List<userDataModel> findByServiceType(String serviceType);

    // Find user by customer number
    Optional<userDataModel> findByCustomerNumber(Integer customerNumber);

    // Check if email exists
    boolean existsByEmail(String email);

    // Check if customer number exists
    boolean existsByCustomerNumber(Integer customerNumber);

    // ✅ New methods for phone number
    Optional<userDataModel> findByPhoneNumber(String phoneNumber);
    boolean existsByPhoneNumber(String phoneNumber);
}