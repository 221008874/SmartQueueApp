package org.boda.server.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "queue_sequences")
public class QueueSequenceModel{

    @Id
    @Column(name = "service_type") // Explicit column name
    private String serviceType; // Banking, Support, Teller, Loans

    @Column(name = "last_sequence", nullable = false)
    private Integer lastSequence = 0;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    // Constructors
    public QueueSequenceModel() {}

    public QueueSequenceModel(String serviceType) {
        this.serviceType = serviceType;
    }

    // Getters and Setters
    public String getServiceType() { return serviceType; }
    public void setServiceType(String serviceType) { this.serviceType = serviceType; }

    public Integer getLastSequence() { return lastSequence; }
    public void setLastSequence(Integer lastSequence) { this.lastSequence = lastSequence; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}