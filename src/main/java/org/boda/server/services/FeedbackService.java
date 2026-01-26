// File: org/boda/server/services/FeedbackService.java
package org.boda.server.services;

import org.boda.server.dto.FeedbackDto;
import org.boda.server.model.FeedbackModel;
import org.boda.server.repository.FeedbackRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class FeedbackService {

    @Autowired
    private FeedbackRepository feedbackRepository;

    public void saveFeedback(FeedbackModel feedback) {
        feedbackRepository.save(feedback);
    }
    public List<FeedbackDto> getAllFeedback() {
        List<FeedbackModel> feedbackModels = feedbackRepository.findAllFeedbackOrderedByDate();
        return feedbackModels.stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    private FeedbackDto convertToDto(FeedbackModel model) {
        FeedbackDto dto = new FeedbackDto();
        dto.setId(model.getId());
        dto.setEmail(model.getEmail());
        dto.setServiceType(model.getServiceType());
        dto.setRating(model.getRating());
        dto.setFeedback(model.getFeedback());
        dto.setSubmittedAt(model.getSubmittedAt());
        return dto;
    }
    // Add other methods like getFeedbackByService, etc., if needed for reports
}