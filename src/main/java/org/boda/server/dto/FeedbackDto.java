package org.boda.server.dto;

import java.time.LocalDateTime;

public class FeedbackDto {
    private Long id;
    private String email; // For context, not full PII
    private String serviceType;
    private Integer rating;
    private String feedback;
    private LocalDateTime submittedAt;

    // Constructors, Getters, and Setters
    public FeedbackDto() {}

    // ... (standard getters and setters) ...

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getServiceType() {
        return serviceType;
    }

    public void setServiceType(String serviceType) {
        this.serviceType = serviceType;
    }

    public Integer getRating() {
        return rating;
    }

    public void setRating(Integer rating) {
        this.rating = rating;
    }

    public String getFeedback() {
        return feedback;
    }

    public void setFeedback(String feedback) {
        this.feedback = feedback;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(LocalDateTime submittedAt) {
        this.submittedAt = submittedAt;
    }
}