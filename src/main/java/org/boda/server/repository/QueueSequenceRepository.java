package org.boda.server.repository;

import org.boda.server.model.QueueSequenceModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
public interface QueueSequenceRepository extends JpaRepository<QueueSequenceModel, String> {

    Optional<QueueSequenceModel> findByServiceType(String serviceType);

    // ✅ CRITICAL: Use @Modifying and @Transactional for update queries
    @Modifying
    @Transactional
    @Query("UPDATE QueueSequenceModel q SET q.lastSequence = q.lastSequence + 1, q.updatedAt = CURRENT_TIMESTAMP WHERE q.serviceType = :serviceType")
    void incrementSequence(@Param("serviceType") String serviceType);
}