// File: org/boda/server/services/UserService.java
package org.boda.server.services;

import org.boda.server.dto.HourlyDataDto;
import org.boda.server.dto.TicketReportDto;
import org.boda.server.model.QueueSequenceModel;
import org.boda.server.model.userDataModel;
import org.boda.server.repository.QueueSequenceRepository;
import org.boda.server.repository.UserRepository;
import org.boda.server.requests.QueueNumberGeneratorUtility;
import org.boda.server.requests.UserRegistrationRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class UserService { // ✅ This is the implementation, not an interface

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private QueueSequenceRepository queueSequenceRepository;

    // ADD THIS FIELD for making HTTP calls to AWS
    private final RestTemplate restTemplate = new RestTemplate();

    // ✅ ENHANCED getUserByEmail with validation
    public Optional<userDataModel> getUserByEmail(String email) {
        System.out.println("🔍 UserService: Searching for user with email: '" + email + "'");
        Optional<userDataModel> userOpt = userRepository.findByEmail(email);
        if (userOpt.isPresent()) {
            userDataModel user = userOpt.get();
            System.out.println("✅ UserService: Found user in DB. Email: '" + user.getEmail() + "', ticket: '" + user.getCustomerNumber() + "', status: '" + user.getTicketStatus() + "'");
            // ✅ CRITICAL: Validate that the email in the returned object matches the requested email
            if (!email.equals(user.getEmail())) {
                System.err.println("❌ SECURITY ALERT: Repository returned user with mismatched email! Requested: '" + email + "', Returned: '" + user.getEmail() + "'");
                return Optional.empty(); // Return empty if mismatch
            }
            return Optional.of(user);
        } else {
            System.out.println("❌ UserService: No user found in DB for email: '" + email + "'");
            return Optional.empty();
        }
    }

    public List<userDataModel> getAllUsers() {
        return userRepository.findAll();
    }

    public Optional<userDataModel> getUserById(Long id) {
        return userRepository.findById(id);
    }

    public List<userDataModel> getUsersByServiceType(String serviceType) {
        return userRepository.findByServiceType(serviceType);
    }

    public Optional<userDataModel> getUserByCustomerNumber(String customerNumber) {
        return userRepository.findByCustomerNumber(customerNumber);
    }

    public userDataModel registerUser(UserRegistrationRequest request) {
        System.out.println("🔍 UserService: Registering user with email: '" + request.getEmail() + "'");

        if (userRepository.existsByEmail(request.getEmail())) {
            System.out.println("❌ UserService: Registration failed - Email already exists: '" + request.getEmail() + "'");
            throw new RuntimeException("Email already exists: " + request.getEmail());
        }
        if (userRepository.existsByPhoneNumber(request.getPhoneNumber())) {
            System.out.println("❌ UserService: Registration failed - Phone number already exists: '" + request.getPhoneNumber() + "'");
            throw new RuntimeException("Phone number already exists: " + request.getPhoneNumber());
        }

        userDataModel user = new userDataModel();
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setPhoneNumber(request.getPhoneNumber());
        user.setTicketStatus("INACTIVE"); // Default status

        userDataModel savedUser = userRepository.save(user);
        System.out.println("✅ UserService: User registered successfully with email: '" + savedUser.getEmail() + "'");
        return savedUser;
    }

    public userDataModel updateUser(Long id, userDataModel userDetails) {
        userDataModel user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));

        // Check email uniqueness (excluding current user)
        if (!user.getEmail().equals(userDetails.getEmail()) &&
                userRepository.existsByEmail(userDetails.getEmail())) {
            throw new RuntimeException("Email already exists: " + userDetails.getEmail());
        }

        // Check customer number uniqueness (excluding current user)
        if (userDetails.getCustomerNumber() != null &&
                !userDetails.getCustomerNumber().equals(user.getCustomerNumber()) &&
                userRepository.existsByCustomerNumber(userDetails.getCustomerNumber())) {
            throw new RuntimeException("Customer number already exists: " + userDetails.getCustomerNumber());
        }

        user.setName(userDetails.getName());
        user.setEmail(userDetails.getEmail());
        user.setServiceType(userDetails.getServiceType());
        user.setCustomerNumber(userDetails.getCustomerNumber());
        user.setTicketStatus(userDetails.getTicketStatus());
        user.setUpdatedAt(LocalDateTime.now());

        // Only encode password if it's being changed
        if (userDetails.getPassword() != null && !userDetails.getPassword().isEmpty()) {
            user.setPassword(passwordEncoder.encode(userDetails.getPassword()));
        }

        return userRepository.save(user);
    }

    public void deleteUser(Long id) {
        if (!userRepository.existsById(id)) {
            throw new RuntimeException("User not found with id: " + id);
        }
        userRepository.deleteById(id);
    }


    @Transactional
    public userDataModel assignQueue(String email, String serviceType) {
        System.out.println("🔍 UserService: Assigning queue for email: '" + email + "', service: '" + serviceType + "'");

        // Find the user by email
        Optional<userDataModel> userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty()) {
            System.out.println("❌ UserService: User not found for email: '" + email + "'");
            throw new RuntimeException("User not found with email: " + email);
        }
        userDataModel user = userOpt.get();

        // ✅ CRITICAL: Validate that the email matches the found user (double-check)
        if (!email.equals(user.getEmail())) {
            System.err.println("❌ SECURITY ALERT: User found with mismatched email in assignQueue! Requested: '" + email + "', Found: '" + user.getEmail() + "'");
            throw new RuntimeException("Security error: User email mismatch");
        }

        // Validate service type
        if (!isValidServiceType(serviceType)) {
            System.out.println("❌ UserService: Invalid service type: '" + serviceType + "'");
            throw new RuntimeException("Invalid service type: " + serviceType);
        }

        // ✅ CRITICAL: Check if user already has an *ACTIVE* ticket before assigning a new one
        if (hasValidActiveTicket(user)) {
            String existingTicket = user.getCustomerNumber() + " (" + user.getServiceType() + ")";
            System.out.println("❌ UserService: User '" + email + "' already has an active ticket: " + existingTicket);
            throw new RuntimeException("You already have an active ticket: " + existingTicket + ". Please cancel it first.");
        }

        // Reset any previous ticket data if status is inconsistent
        if ("ACTIVE".equals(user.getTicketStatus()) && !hasValidActiveTicket(user)) {
            System.out.println("🔄 UserService: Auto-fixing inconsistent ticket status for user: '" + email + "'");
            user.setTicketStatus("INACTIVE");
            user.setCustomerNumber(null);
            user.setServiceType(null);
        }

        // Assign service type
        user.setServiceType(serviceType);

        // Generate next queue number with prefix
        String queueNumber = generateNextQueueNumber(serviceType);
        user.setCustomerNumber(queueNumber);
        user.setTicketStatus("ACTIVE");
        // **** CRITICAL CHANGE: Update createdAt to NOW when a ticket is assigned ****
        user.setCreatedAt(LocalDateTime.now()); // This updates the ticket's creation timestamp
        user.setUpdatedAt(LocalDateTime.now());

        userDataModel updatedUser = userRepository.save(user);
        System.out.println("✅ UserService: Ticket assigned successfully to user '" + updatedUser.getEmail() + "', ticket: " + updatedUser.getCustomerNumber());

        // *** NEW STEP: Add user to Active Queue on AWS ***
        addActiveTicketToAws(updatedUser.getEmail(), updatedUser.getServiceType(), updatedUser.getCustomerNumber());

        // *** NEW STEP: Sync User's Ticket Status to AWS ***
        updateTicketStatusOnAws(updatedUser.getEmail(), updatedUser.getTicketStatus(), updatedUser.getServiceType(), updatedUser.getCustomerNumber());

        // *** NEW STEP: Sync Overall Queue State to AWS (Optional, depends on your definition of state) ***
        String nextTicketForService = queueNumber; // The one we just assigned
        String currentTicketForService = getCurrentlyServingTicketNumber(serviceType); // Implement this logic
        updateQueueStateOnAws(serviceType, currentTicketForService, nextTicketForService); // Pass the determined state

        return updatedUser;
    }


    // *** ADD THESE HELPER METHODS ***
    // You need to implement these based on your logic for determining "current" and "next" tickets for a service
    // This might involve querying the users table for ACTIVE tickets of a specific service type and sorting them.
    private String getCurrentlyServingTicketNumber(String serviceType) {
        // Example logic: Find the lowest active ticket number for the service type that is not cancelled/completed
        // This is a complex query depending on your status definitions (ACTIVE, CALLED, SERVED, etc.)
        // For now, return a placeholder or implement the complex query.
        // List<userDataModel> activeTickets = userRepository.findByServiceTypeAndTicketStatus(serviceType, "ACTIVE");
        // return activeTickets.stream().mapToInt(u -> extractNumber(u.getCustomerNumber())).min().orElse(0);
        System.out.println("⚠️ Local Server: getCurrentlyServingTicketNumber not fully implemented for service: " + serviceType);
        return null; // Placeholder - implement properly
    }

    // ✅ ENHANCED cancelTicket with validation
    public userDataModel cancelTicket(String email) {
        System.out.println("🔍 UserService: Cancelling ticket for email: '" + email + "'");

        // Find the user by email
        Optional<userDataModel> userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty()) {
            System.out.println("❌ UserService: User not found for email: '" + email + "'");
            throw new RuntimeException("User not found with email: " + email);
        }
        userDataModel user = userOpt.get();

        // ✅ CRITICAL: Validate that the email matches the found user (double-check)
        if (!email.equals(user.getEmail())) {
            System.err.println("❌ SECURITY ALERT: User found with mismatched email in cancelTicket! Requested: '" + email + "', Found: '" + user.getEmail() + "'");
            throw new RuntimeException("Security error: User email mismatch");
        }

        // Only cancel if ticket is active
        if ("ACTIVE".equalsIgnoreCase(user.getTicketStatus()) && user.getCustomerNumber() != null) {
            user.setTicketStatus("CANCELLED");
            user.setServiceCancelledAt(LocalDateTime.now());
            user.setUpdatedAt(LocalDateTime.now());
        } else {
            System.out.println("❌ UserService: No active ticket found for user: '" + email + "'");
            throw new RuntimeException("No active ticket found for user: " + email);
        }

        userDataModel updatedUser = userRepository.save(user);
        System.out.println("✅ UserService: Ticket cancelled successfully for user '" + updatedUser.getEmail() + "'");

        // *** NEW STEP: Remove user from Active Queue on AWS ***
        removeActiveTicketFromAws(updatedUser.getEmail(), updatedUser.getServiceType());

        // *** NEW STEP: Sync User's Ticket Status to AWS ***
        updateTicketStatusOnAws(updatedUser.getEmail(), updatedUser.getTicketStatus(), updatedUser.getServiceType(), updatedUser.getCustomerNumber());

        return updatedUser;
    }

    // ADD A COMPLETE TICKET METHOD


    public List<userDataModel> getQueueByService(String serviceType) {
        return userRepository.findByServiceType(serviceType).stream()
                .filter(user -> "ACTIVE".equals(user.getTicketStatus()))
                .toList();
    }

    public List<userDataModel> searchUsers(String query) {
        return userRepository.searchUsers(query);
    }

    // FIXED METHOD - REMOVED 'notes' PARAMETER

    public List<userDataModel> getActiveCustomersByServiceType(String serviceType) {
        return userRepository.findByServiceTypeAndTicketStatus(serviceType, "ACTIVE");
    }

    public List<userDataModel> getActiveCustomers() {
        return userRepository.findByTicketStatus("ACTIVE");
    }

    // ✅ ADD THIS HELPER METHOD to validate active tickets
    private boolean hasValidActiveTicket(userDataModel user) {
        boolean isValid = user != null &&
                "ACTIVE".equals(user.getTicketStatus()) &&
                user.getCustomerNumber() != null &&
                !user.getCustomerNumber().trim().isEmpty() &&
                user.getServiceType() != null &&
                !user.getServiceType().trim().isEmpty();
        System.out.println("🔍 UserService: Valid active ticket check for user '" + (user != null ? user.getEmail() : "null") + "': " + isValid);
        return isValid;
    }

    // ✅ ADD THIS VALIDATION METHOD
    private boolean isValidServiceType(String serviceType) {
        if (serviceType == null) return false;
        boolean isValid = List.of("Banking", "Support", "Teller", "Loans").contains(serviceType);
        System.out.println("🔍 UserService: Service type '" + serviceType + "' is valid: " + isValid);
        return isValid;
    }

    private String generateNextQueueNumber(String serviceType) {
        System.out.println("🔍 UserService: Generating next queue number for service: '" + serviceType + "'");
        // Get or create sequence for this service type
        QueueSequenceModel sequence = queueSequenceRepository.findByServiceType(serviceType)
                .orElseGet(() -> {
                    // Create new sequence if it doesn't exist
                    QueueSequenceModel newSequence = new QueueSequenceModel(serviceType);
                    System.out.println("🆕 UserService: Created new queue sequence for: '" + serviceType + "'");
                    return queueSequenceRepository.save(newSequence);
                });

        // Increment sequence atomically in the DB
        queueSequenceRepository.incrementSequence(serviceType);
        System.out.println("🔄 UserService: Incremented sequence for service: '" + serviceType + "'");

        // Fetch the updated sequence to get the new number
        QueueSequenceModel updatedSequence = queueSequenceRepository.findByServiceType(serviceType)
                .orElseThrow(() -> {
                    System.err.println("❌ UserService: Failed to get updated sequence for: '" + serviceType + "'");
                    return new RuntimeException("Failed to get updated sequence for: " + serviceType);
                });

        // Generate formatted queue number
        String queueNumber = QueueNumberGeneratorUtility.generateQueueNumber(serviceType, updatedSequence.getLastSequence());
        System.out.println("🎫 UserService: Generated queue number: '" + queueNumber + "' for service: '" + serviceType + "'");

        return queueNumber;
    }

    // **** NEW METHODS FOR SYNCHRONIZATION TO AWS ****

    // NEW METHOD: Sync Overall Queue State to AWS (e.g., current/next ticket for service)
    private void updateQueueStateOnAws(String serviceType, String currentTicket, String nextTicket) {
        System.out.println("🔄 Local Server: Attempting to update queue state on AWS for service: " + serviceType);
        System.out.println("   Current Ticket: " + currentTicket);
        System.out.println("   Next Ticket: " + nextTicket);

        // Prepare the URL for the AWS endpoint
        String awsUrl = "http://16.171.230.82:8080/api/users/update-queue-state"; // Ensure this is correct

        UpdateQueueStateRequest request = new UpdateQueueStateRequest();
        request.setServiceType(serviceType);
        request.setCurrentTicketNumber(currentTicket);
        request.setNextTicketNumber(nextTicket);

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("Content-Type", "application/json");
            // Add auth header if required by AWS server (e.g., API key)
            headers.set("X-API-Key", "221008874"); // Use the API key

            HttpEntity<UpdateQueueStateRequest> entity = new HttpEntity<>(request, headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    awsUrl,
                    HttpMethod.POST,
                    entity,
                    String.class
            );

            System.out.println("📤 Local Server: Sent update to AWS. Status: " + response.getStatusCodeValue());
            if (response.getStatusCode().is2xxSuccessful()) {
                System.out.println("✅ Local Server: Successfully updated queue state on AWS for service: " + serviceType);
            } else {
                System.err.println("❌ Local Server: AWS returned non-success status: " + response.getStatusCode() + " for service: " + serviceType);
                System.err.println("   Response Body: " + response.getBody());
                // Consider retry logic or alerting here
            }
        } catch (Exception e) {
            System.err.println("❌ Local Server: Error calling AWS to update queue state for service " + serviceType + ": " + e.getMessage());
            e.printStackTrace(); // Log the full stack trace for detailed debugging
        }
    }

    // NEW METHOD: Sync User's Ticket Status to AWS
    private void updateTicketStatusOnAws(String email, String ticketStatus, String serviceType, String customerNumber) {
        System.out.println("🔄 Local Server: Attempting to update user ticket status on AWS for email: " + email + ", status: " + ticketStatus);

        String awsUrl = "http://16.171.230.82:8080/api/users/ticket-status"; // Update URL if needed

        UpdateUserTicketStatusRequest request = new UpdateUserTicketStatusRequest();
        request.setEmail(email);
        request.setTicketStatus(ticketStatus);
        request.setServiceType(serviceType);
        request.setCustomerNumber(customerNumber);

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("Content-Type", "application/json");
            headers.set("X-API-Key", "221008874"); // Use the same key

            HttpEntity<UpdateUserTicketStatusRequest> entity = new HttpEntity<>(request, headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    awsUrl,
                    HttpMethod.POST, // Or POST, depending on your AWS endpoint mapping
                    entity,
                    String.class
            );

            if (response.getStatusCode().is2xxSuccessful()) {
                System.out.println("✅ Local Server: Successfully updated ticket status on AWS for user: " + email + " to " + ticketStatus);
            } else {
                System.err.println("❌ Local Server: AWS returned non-success status: " + response.getStatusCode() + " for user: " + email);
                System.err.println("Response Body: " + response.getBody());
            }
        } catch (Exception e) {
            System.err.println("❌ Local Server: Error calling AWS to update ticket status for user " + email + ": " + e.getMessage());
            e.printStackTrace();
        }
    }

    // NEW METHOD: Add user to Active Queue on AWS
    private void addActiveTicketToAws(String email, String serviceType, String customerNumber) {
        System.out.println("🔄 Local Server: Attempting to add active ticket to AWS for email: " + email + ", service: " + serviceType + ", number: " + customerNumber);

        String awsUrl = "http://16.171.230.82:8080/api/users/queues/active"; // Update URL if needed

        AddActiveTicketRequest request = new AddActiveTicketRequest();
        request.setEmail(email);
        request.setServiceType(serviceType);
        request.setCustomerNumber(customerNumber);

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("Content-Type", "application/json");
            headers.set("X-API-Key", "221008874"); // Use the same key

            HttpEntity<AddActiveTicketRequest> entity = new HttpEntity<>(request, headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    awsUrl,
                    HttpMethod.POST,
                    entity,
                    String.class
            );

            if (response.getStatusCode().is2xxSuccessful()) {
                System.out.println("✅ Local Server: Successfully added active ticket to AWS for user: " + email);
            } else {
                System.err.println("❌ Local Server: AWS returned non-success status: " + response.getStatusCode() + " for user: " + email);
                System.err.println("Response Body: " + response.getBody());
            }
        } catch (Exception e) {
            System.err.println("❌ Local Server: Error calling AWS to add active ticket for user " + email + ": " + e.getMessage());
            e.printStackTrace();
        }
    }

    // NEW METHOD: Remove user from Active Queue on AWS
    private void removeActiveTicketFromAws(String email, String serviceType) {
        System.out.println("🔄 Local Server: Attempting to remove active ticket from AWS for email: " + email + ", service: " + serviceType);

        String awsUrl = "http://16.171.230.82:8080/api/users/queues/active"; // Update URL if needed

        RemoveActiveTicketRequest request = new RemoveActiveTicketRequest();
        request.setEmail(email);
        request.setServiceType(serviceType);

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("Content-Type", "application/json");
            headers.set("X-API-Key", "221008874"); // Use the same key

            HttpEntity<RemoveActiveTicketRequest> entity = new HttpEntity<>(request, headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    awsUrl,
                    HttpMethod.DELETE, // Use DELETE method
                    entity,
                    String.class
            );

            if (response.getStatusCode().is2xxSuccessful()) {
                System.out.println("✅ Local Server: Successfully removed active ticket from AWS for user: " + email);
            } else {
                System.err.println("❌ Local Server: AWS returned non-success status: " + response.getStatusCode() + " for user: " + email);
                System.err.println("Response Body: " + response.getBody());
            }
        } catch (Exception e) {
            System.err.println("❌ Local Server: Error calling AWS to remove active ticket for user " + email + ": " + e.getMessage());
            e.printStackTrace();
        }
    }


    // ADD OR UPDATE THE completeTicket METHOD
    @Transactional
    public userDataModel completeTicket(String email) {
        System.out.println("🔍 Local Server UserService: Completing ticket for email: '" + email + "'");

        Optional<userDataModel> userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty()) {
            System.out.println("❌ Local Server UserService: User not found for email: '" + email + "'");
            throw new RuntimeException("User not found with email: " + email);
        }
        userDataModel user = userOpt.get();

        // ✅ CRITICAL: Validate that the email matches the found user (double-check)
        if (!email.equals(user.getEmail())) {
            System.err.println("❌ SECURITY ALERT: User found with mismatched email in completeTicket! Requested: '" + email + "', Found: '" + user.getEmail() + "'");
            throw new RuntimeException("Security error: User email mismatch");
        }

        // Check if ticket is active before completing
        if (!"ACTIVE".equalsIgnoreCase(user.getTicketStatus())) {
            System.out.println("❌ Local Server UserService: No active ticket to complete for user: '" + email + "'");
            throw new RuntimeException("No active ticket found for user: " + email);
        }

        // Update local server status
        user.setTicketStatus("COMPLETED"); // Or "FINISHED" depending on your terminology
        user.setServiceCompletedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());

        userDataModel updatedUser = userRepository.save(user);
        System.out.println("✅ Local Server UserService: Ticket marked as COMPLETED for user '" + updatedUser.getEmail() + "'");

        // *** CRITICAL NEW STEP: Remove user from Active Queue on AWS ***
        // This is the missing piece for COMPLETION!
        removeActiveTicketFromAws(updatedUser.getEmail(), updatedUser.getServiceType());

        // *** NEW STEP: Sync User's Ticket Status to AWS ***
        updateTicketStatusOnAws(updatedUser.getEmail(), updatedUser.getTicketStatus(), updatedUser.getServiceType(), updatedUser.getCustomerNumber());

        return updatedUser;
    }
    // ADD THIS METHOD
    public void removeActiveTicketFromAwsOnStatusChange(String email, String serviceType) {
        System.out.println("🔄 Local Server: Attempting to remove active ticket from AWS for email: " + email + " (via status change to COMPLETED/CANCELLED)");

        String awsUrl = "http://16.171.230.82:8080/api/users/queues/active"; // Use the same URL as before

        RemoveActiveTicketRequest request = new RemoveActiveTicketRequest();
        request.setEmail(email);
        request.setServiceType(serviceType);

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("Content-Type", "application/json");
            headers.set("X-API-Key", "221008874"); // Use the same API key

            HttpEntity<RemoveActiveTicketRequest> entity = new HttpEntity<>(request, headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    awsUrl,
                    HttpMethod.DELETE, // Use DELETE method
                    entity,
                    String.class
            );

            if (response.getStatusCode().is2xxSuccessful()) {
                System.out.println("✅ Local Server: Successfully removed active ticket from AWS for user: " + email + " (via status change)");
            } else {
                System.err.println("❌ Local Server: AWS returned non-success status: " + response.getStatusCode() + " for user: " + email + " (via status change)");
                System.err.println("Response Body: " + response.getBody());
            }
        } catch (Exception e) {
            System.err.println("❌ Local Server: Error calling AWS to remove active ticket for user " + email + " (via status change): " + e.getMessage());
            e.printStackTrace();
        }
    }
    public userDataModel updateServiceStatus(Long userId, String newStatus) {
        Optional<userDataModel> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) {
            throw new RuntimeException("User not found with ID: " + userId);
        }

        userDataModel user = userOpt.get();
        String oldStatus = user.getTicketStatus(); // Keep track of old status for logging/sync decisions

        user.setTicketStatus(newStatus.toUpperCase());

        // Update timestamps based on status
        if ("COMPLETED".equalsIgnoreCase(newStatus)) {
            user.setServiceCompletedAt(LocalDateTime.now());
            user.setServiceCancelledAt(null); // Clear cancelled if completed
        } else if ("CANCELLED".equalsIgnoreCase(newStatus)) {
            user.setServiceCancelledAt(LocalDateTime.now());
            user.setServiceCompletedAt(null); // Clear completed if cancelled
        } else if ("ACTIVE".equalsIgnoreCase(newStatus)) {
            // Optionally clear both if becoming active again
            user.setServiceCompletedAt(null);
            user.setServiceCancelledAt(null);
        }

        user.setUpdatedAt(LocalDateTime.now());
        userDataModel updatedUser = userRepository.save(user);

        System.out.println("✅ UserService: Updated status for user ID " + userId + " from '" + oldStatus + "' to '" + newStatus + "'");

        // *** CRITICAL SYNC: Check if the status change requires AWS synchronization ***
        if ("COMPLETED".equalsIgnoreCase(newStatus) || "CANCELLED".equalsIgnoreCase(newStatus)) {
            System.out.println("🔄 Local Server Service: Detected status change to " + newStatus + " for user ID: " + userId + ", email: " + updatedUser.getEmail());
            // Trigger sync to remove from AWS active list
            removeActiveTicketFromAwsOnStatusChange(updatedUser.getEmail(), updatedUser.getServiceType());
        }

        // *** NEW: ALSO SYNC THE NEW STATUS TO AWS USER RECORD ***
        // This is the missing piece - sync the status change to AWS
        updateTicketStatusOnAws(updatedUser.getEmail(), updatedUser.getTicketStatus(), updatedUser.getServiceType(), updatedUser.getCustomerNumber());

        return updatedUser;
    }

    // ADD THE REQUEST DTO CLASSES for the new calls (if not using a shared package)
    public static class UpdateQueueStateRequest {
        private String serviceType;
        private String currentTicketNumber;
        private String nextTicketNumber;

        public String getServiceType() { return serviceType; }
        public void setServiceType(String serviceType) { this.serviceType = serviceType; }
        public String getCurrentTicketNumber() { return currentTicketNumber; }
        public void setCurrentTicketNumber(String currentTicketNumber) { this.currentTicketNumber = currentTicketNumber; }
        public String getNextTicketNumber() { return nextTicketNumber; }
        public void setNextTicketNumber(String nextTicketNumber) { this.nextTicketNumber = nextTicketNumber; }
    }

    public static class UpdateUserTicketStatusRequest {
        private String email;
        private String ticketStatus; // ACTIVE, CANCELLED, COMPLETED
        private String serviceType; // Might be needed
        private String customerNumber; // Might be needed

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getTicketStatus() { return ticketStatus; }
        public void setTicketStatus(String ticketStatus) { this.ticketStatus = ticketStatus; }
        public String getServiceType() { return serviceType; }
        public void setServiceType(String serviceType) { this.serviceType = serviceType; }
        public String getCustomerNumber() { return customerNumber; }
        public void setCustomerNumber(String customerNumber) { this.customerNumber = customerNumber; }
    }

    public static class AddActiveTicketRequest {
        private String email;
        private String serviceType;
        private String customerNumber;

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getServiceType() { return serviceType; }
        public void setServiceType(String serviceType) { this.serviceType = serviceType; }
        public String getCustomerNumber() { return customerNumber; }
        public void setCustomerNumber(String customerNumber) { this.customerNumber = customerNumber; }
    }

    public static class RemoveActiveTicketRequest {
        private String email;
        private String serviceType;

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getServiceType() { return serviceType; }
        public void setServiceType(String serviceType) { this.serviceType = serviceType; }
    }


    // ADD THIS NEW METHOD
    public TicketReportDto generateTicketReport(LocalDate reportDate, String reportType) {
        // 1. Fetch all tickets for the given date
        LocalDateTime startOfDay = reportDate.atStartOfDay();
        LocalDateTime startOfNextDay = reportDate.plusDays(1).atStartOfDay();

        // 2. Fetch all tickets for the given date RANGE
        List<userDataModel> allDailyTickets = userRepository.findTicketsByDate(startOfDay, startOfNextDay);
        // 2. Apply status filter based on reportType
        List<userDataModel> filteredTickets = filterTicketsByStatus(allDailyTickets, reportType);

        // 3. Create the report object
        TicketReportDto report = new TicketReportDto(reportDate);
        report.setTotalTickets(filteredTickets.size());

        // 4. Set counts for all statuses (for the summary panel)
        report.setActiveCount((int) allDailyTickets.stream()
                .filter(t -> "ACTIVE".equalsIgnoreCase(t.getTicketStatus()))
                .count());
        report.setCompletedCount((int) allDailyTickets.stream()
                .filter(t -> "COMPLETED".equalsIgnoreCase(t.getTicketStatus()))
                .count());
        report.setCancelledCount((int) allDailyTickets.stream()
                .filter(t -> "CANCELLED".equalsIgnoreCase(t.getTicketStatus()))
                .count());

        // 5. Generate hourly data
        report.setHourlyData(generateHourlyData(filteredTickets));

        return report;
    }

    // Helper method to filter tickets by status
    private List<userDataModel> filterTicketsByStatus(List<userDataModel> tickets, String reportType) {
        switch (reportType) {
            case "ACTIVE":
                return tickets.stream()
                        .filter(t -> "ACTIVE".equalsIgnoreCase(t.getTicketStatus()))
                        .collect(Collectors.toList());
            case "COMPLETED":
                return tickets.stream()
                        .filter(t -> "COMPLETED".equalsIgnoreCase(t.getTicketStatus()))
                        .collect(Collectors.toList());
            case "CANCELLED":
                return tickets.stream()
                        .filter(t -> "CANCELLED".equalsIgnoreCase(t.getTicketStatus()))
                        .collect(Collectors.toList());
            case "ACTIVE_COMPLETED":
                return tickets.stream()
                        .filter(t -> "ACTIVE".equalsIgnoreCase(t.getTicketStatus()) ||
                                "COMPLETED".equalsIgnoreCase(t.getTicketStatus()))
                        .collect(Collectors.toList());
            case "ALL":
            default:
                return new ArrayList<>(tickets);
        }
    }

    // Helper method to generate hourly data
    private List<HourlyDataDto> generateHourlyData(List<userDataModel> tickets) {
        // Initialize a map for all 24 hours
        Map<Integer, Integer> hourlyMap = new HashMap<>();
        for (int hour = 0; hour < 24; hour++) {
            hourlyMap.put(hour, 0);
        }

        // Count tickets per hour
        for (userDataModel ticket : tickets) {
            if (ticket.getCreatedAt() != null) {
                int hour = ticket.getCreatedAt().getHour();
                hourlyMap.put(hour, hourlyMap.get(hour) + 1);
            }
        }

        // Convert to list of DTOs, filtering out hours with 0 count if desired
        return hourlyMap.entrySet().stream()
                .filter(entry -> entry.getValue() > 0) // Only include hours with data
                .map(entry -> new HourlyDataDto(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparing(HourlyDataDto::getHour))
                .collect(Collectors.toList());
    }

}


/*
*
*     getUserByEmail() - Lines 46-62

    getAllUsers() - Lines 64-66

    getUserById() - Lines 68-70

    getUsersByServiceType() - Lines 72-74

    getUserByCustomerNumber() - Lines 76-78

    registerUser() - Lines 80-103

    updateUser() - Lines 105-135

    deleteUser() - Lines 137-142

    assignQueue() - Lines 145-209

    getCurrentlyServingTicketNumber() - Lines 211-218

    cancelTicket() - Lines 221-257

    getQueueByService() - Lines 262-266

    searchUsers() - Lines 268-270

    getActiveCustomersByServiceType() - Lines 274-276

    getActiveCustomers() - Lines 278-280

    hasValidActiveTicket() - Lines 283-291

    isValidServiceType() - Lines 294-300

    generateNextQueueNumber() - Lines 302-326

    updateQueueStateOnAws() - Lines 329-371

    updateTicketStatusOnAws() - Lines 374-408

    addActiveTicketToAws() - Lines 411-445

    removeActiveTicketFromAws() - Lines 448-482

    completeTicket() - Lines 487-517

    removeActiveTicketFromAwsOnStatusChange() - Lines 519-553

    updateServiceStatus() - Lines 555-587
*
*
* */