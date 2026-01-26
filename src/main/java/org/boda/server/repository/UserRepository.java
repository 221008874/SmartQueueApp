// File: org/boda/server/repository/UserRepository.java
package org.boda.server.repository;

import org.boda.server.model.userDataModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<userDataModel, Long> {
    Optional<userDataModel> findByResetPasswordToken(String token);

    // ✅ ENHANCED: Use explicit query annotation for clarity and debugging
    @Query("SELECT u FROM userDataModel u WHERE u.email = :email")
    Optional<userDataModel> findByEmail(@Param("email") String email);

    Optional<userDataModel> findByEmailAndServiceType(String email, String serviceType);
    List<userDataModel> findByServiceType(String serviceType);

    // ✅ ENHANCED: Use explicit query annotation for clarity and debugging
    @Query("SELECT u FROM userDataModel u WHERE u.customerNumber = :customerNumber")
    Optional<userDataModel> findByCustomerNumber(@Param("customerNumber") String customerNumber);

    // ✅ ENHANCED: Use explicit query annotation for clarity and debugging
    @Query("SELECT u FROM userDataModel u WHERE u.phoneNumber = :phoneNumber")
    Optional<userDataModel> findByPhoneNumber(@Param("phoneNumber") String phoneNumber);

    // ✅ ENHANCED: Use explicit query annotation for clarity and debugging
    @Query("SELECT CASE WHEN COUNT(u) > 0 THEN true ELSE false END FROM userDataModel u WHERE u.customerNumber = :customerNumber")
    boolean existsByCustomerNumber(@Param("customerNumber") String customerNumber);

    boolean existsByEmail(String email);
    boolean existsByPhoneNumber(String phoneNumber);

    // ✅ SEARCH METHOD (already good)
    @Query("SELECT u FROM userDataModel u WHERE " +
            "LOWER(u.name) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(u.email) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(u.phoneNumber) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "CAST(u.customerNumber AS string) LIKE CONCAT('%', :query, '%')")
    List<userDataModel> searchUsers(@Param("query") String query);

    // ✅ ACTIVE CUSTOMERS BY TICKET STATUS (already good)
    @Query("SELECT u FROM userDataModel u WHERE u.ticketStatus = :ticketStatus")
    List<userDataModel> findByTicketStatus(@Param("ticketStatus") String ticketStatus);

    // ✅ ACTIVE CUSTOMERS BY SERVICE TYPE AND TICKET STATUS (already good)
    @Query("SELECT u FROM userDataModel u WHERE u.serviceType = :serviceType AND u.ticketStatus = :ticketStatus")
    List<userDataModel> findByServiceTypeAndTicketStatus(
            @Param("serviceType") String serviceType,
            @Param("ticketStatus") String ticketStatus);


    @Query("SELECT u FROM userDataModel u WHERE u.createdAt >= :startOfDay AND u.createdAt < :startOfNextDay")
    List<userDataModel> findTicketsByDate(
            @Param("startOfDay") LocalDateTime startOfDay,
            @Param("startOfNextDay") LocalDateTime startOfNextDay
    );
}