package org.boda.server.repository;

import org.boda.server.model.userDataModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<userDataModel, Long> {
    Optional<userDataModel> findByResetPasswordToken(String token);
    Optional<userDataModel> findByEmail(String email);
    Optional<userDataModel> findByEmailAndServiceType(String email, String serviceType);
    List<userDataModel> findByServiceType(String serviceType);
    Optional<userDataModel> findByCustomerNumber(Integer customerNumber);
    boolean existsByEmail(String email);
    boolean existsByCustomerNumber(Integer customerNumber);
    Optional<userDataModel> findByPhoneNumber(String phoneNumber);
    boolean existsByPhoneNumber(String phoneNumber);

    // ✅ ADD SEARCH METHOD
    @Query("SELECT u FROM userDataModel u WHERE " +
            "LOWER(u.name) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(u.email) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(u.phoneNumber) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "CAST(u.customerNumber AS string) LIKE CONCAT('%', :query, '%')")
    List<userDataModel> searchUsers(@Param("query") String query);
}