package org.boda.server.controller;

import jakarta.validation.Valid;
import org.boda.server.dto.FeedbackDto;
import org.boda.server.dto.TicketReportDto;
import org.boda.server.model.FeedbackModel;
import org.boda.server.model.userDataModel;
import org.boda.server.requests.AuthRequest;
import org.boda.server.requests.UserRegistrationRequest;
import org.boda.server.services.FeedbackService;
import org.boda.server.services.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/users")
@CrossOrigin(origins = "*", allowedHeaders = "*", methods = {RequestMethod.GET, RequestMethod.POST, RequestMethod.PUT, RequestMethod.DELETE, RequestMethod.OPTIONS})
public class userDataController {
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private UserService userService;
    @Autowired
    private FeedbackService feedbackService; // You will need to create this service
    // Get all users
    @GetMapping
    public ResponseEntity<List<userDataModel>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    // Get user by ID
    @GetMapping("/{id}")
    public ResponseEntity<userDataModel> getUserById(@PathVariable Long id) {
        return userService.getUserById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Get user by email - ✅ FIXED: Added explicit logging and validation
    @GetMapping("/email/{email}")
    public ResponseEntity<userDataModel> getUserByEmail(@PathVariable String email) {
        System.out.println("🔍 Controller: Received request for email: " + email);
        Optional<userDataModel> userOpt = userService.getUserByEmail(email);
        if (userOpt.isPresent()) {
            userDataModel user = userOpt.get();
            System.out.println("✅ Controller: Found user in DB with email: " + user.getEmail() + ", ticket: " + user.getCustomerNumber());
            // ✅ CRITICAL: Validate that the email in the returned object matches the requested email
            if (!email.equals(user.getEmail())) {
                System.err.println("❌ SECURITY ALERT: Service returned user with mismatched email! Requested: " + email + ", Returned: " + user.getEmail());
                return ResponseEntity.notFound().build(); // Return 404 if mismatch
            }
            return ResponseEntity.ok(user);
        } else {
            System.out.println("❌ Controller: No user found for email: " + email);
            return ResponseEntity.notFound().build();
        }
    }

    // Get users by service type
    @GetMapping("/service/{serviceType}")
    public ResponseEntity<List<userDataModel>> getUsersByServiceType(@PathVariable String serviceType) {
        return ResponseEntity.ok(userService.getUsersByServiceType(serviceType));
    }

    // Get user by customer number
    @GetMapping("/customer/{customerNumber}")
    public ResponseEntity<userDataModel> getUserByCustomerNumber(@PathVariable String customerNumber) {
        return userService.getUserByCustomerNumber(customerNumber)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody UserRegistrationRequest request) {
        try {
            // Map DTO to entity
            userDataModel user = new userDataModel();
            user.setName(request.getName());
            user.setEmail(request.getEmail());
            user.setPassword(passwordEncoder.encode(request.getPassword()));
            user.setPhoneNumber(request.getPhoneNumber());
            // serviceType and customerNumber = null (assigned later)

            userDataModel saved = userService.registerUser(request);

            return ResponseEntity.status(HttpStatus.CREATED).body(saved);
        } catch (Exception e) {
            Map<String, String> error = Map.of("error", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }

    // Update user
    @PutMapping("/{id}")
    public ResponseEntity<?> updateUser(@PathVariable Long id, @Valid @RequestBody userDataModel userDetails) {
        try {
            userDataModel updatedUser = userService.updateUser(id, userDetails);
            return ResponseEntity.ok(updatedUser);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // Delete user
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteUser(@PathVariable Long id) {
        try {
            userService.deleteUser(id);
            return ResponseEntity.ok(Map.of("message", "User deleted successfully"));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // Health check endpoint
    @GetMapping("/health")
    public String healthCheck() {
        return "User API is running! ✅";
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody AuthRequest request) {
        Optional<userDataModel> userOpt = userService.getUserByEmail(request.getEmail());

        if (userOpt.isEmpty()) {
            return ResponseEntity.status(401).body(Map.of("error", "Invalid credentials"));
        }

        userDataModel user = userOpt.get();

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            return ResponseEntity.status(401).body(Map.of("error", "Invalid credentials"));
        }

        return ResponseEntity.ok(user);
    }

    @PostMapping("/assign-queue")
    public ResponseEntity<?> assignQueue(@RequestBody Map<String, String> request) {
        String email = request.get("email");
        String serviceType = request.get("serviceType");

        if (email == null || email.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Email is required"));
        }
        if (serviceType == null || serviceType.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Service type is required"));
        }

        try {
            System.out.println("🔍 Controller: Assigning queue for email: " + email + ", service: " + serviceType);
            userDataModel updatedUser = userService.assignQueue(email, serviceType);
            System.out.println("✅ Controller: Successfully assigned queue for email: " + email + ", ticket: " + updatedUser.getCustomerNumber());
            return ResponseEntity.ok(updatedUser);
        } catch (Exception e) {
            System.err.println("❌ Controller: Error assigning queue for email: " + email + ", error: " + e.getMessage());
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/cancel-ticket")
    public ResponseEntity<?> cancelTicket(@RequestBody Map<String, String> request) {
        String email = request.get("email");
        if (email == null || email.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Email is required"));
        }

        try {
            System.out.println("🔍 Controller: Cancelling ticket for email: " + email);
            userDataModel user = userService.cancelTicket(email);
            System.out.println("✅ Controller: Successfully cancelled ticket for email: " + email);
            return ResponseEntity.ok(user);
        } catch (Exception e) {
            System.err.println("❌ Controller: Error cancelling ticket for email: " + email + ", error: " + e.getMessage());
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/search")
    public ResponseEntity<List<userDataModel>> searchUsers(@RequestParam String q) {
        try {
            List<userDataModel> results = userService.searchUsers(q);
            return ResponseEntity.ok(results);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // Update service status
    @PutMapping("/{id}/status")
    public ResponseEntity<?> updateServiceStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> statusRequest) {
        try {
            String newStatus = statusRequest.get("status");

            if (newStatus == null || newStatus.trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Status is required"));
            }

            userDataModel updatedUser = userService.updateServiceStatus(id, newStatus);
            return ResponseEntity.ok(updatedUser);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // Get all active customers (waiting for any service)
    @GetMapping("/active")
    public ResponseEntity<List<userDataModel>> getActiveCustomers() {
        return ResponseEntity.ok(userService.getActiveCustomers());
    }

    // Get active customers by specific service type
    @GetMapping("/active/{serviceType}")
    public ResponseEntity<List<userDataModel>> getActiveCustomersByServiceType(@PathVariable String serviceType) {
        return ResponseEntity.ok(userService.getActiveCustomersByServiceType(serviceType));
    }

    // Add this rollback endpoint to your userDataController.java
    @PostMapping("/rollback")
    public ResponseEntity<?> rollbackRegistration(@RequestBody Map<String, String> request) {
        try {
            String email = request.get("email");

            if (email == null || email.trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Email is required for rollback"));
            }

            // Find user by email and delete
            Optional<userDataModel> userOpt = userService.getUserByEmail(email);

            if (userOpt.isPresent()) {
                userService.deleteUser(userOpt.get().getId());
                return ResponseEntity.ok(Map.of("message", "User rollback successful for: " + email));
            } else {
                return ResponseEntity.ok(Map.of("message", "User not found, no rollback needed: " + email));
            }
        } catch (Exception e) {
            Map<String, String> error = Map.of("error", "Rollback failed: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }



    // Inside submitFeedback method
    @PostMapping("/feedback/submit")
    public ResponseEntity<?> submitFeedback(@RequestBody Map<String, String> feedbackRequest) {
        try {
            String email = feedbackRequest.get("email");
            String customerNumber = feedbackRequest.get("customerNumber");
            String serviceType = feedbackRequest.get("serviceType");
            String feedback = feedbackRequest.get("feedback");
            // **** EXTRACT THE RATING FROM THE REQUEST ****
            String ratingStr = feedbackRequest.get("rating");
            Integer rating = null;
            if (ratingStr != null && !ratingStr.trim().isEmpty()) {
                try {
                    rating = Integer.parseInt(ratingStr);
                    // Optional: Validate rating is between 1 and 5
                    if (rating < 1 || rating > 5) {
                        return ResponseEntity.badRequest().body(Map.of("error", "Rating must be between 1 and 5"));
                    }
                } catch (NumberFormatException e) {
                    return ResponseEntity.badRequest().body(Map.of("error", "Invalid rating format"));
                }
            }

            // ... existing validation ...

            FeedbackModel feedbackModel = new FeedbackModel();
            feedbackModel.setEmail(email);
            feedbackModel.setCustomerNumber(customerNumber);
            feedbackModel.setServiceType(serviceType);
            feedbackModel.setFeedback(feedback);
            feedbackModel.setRating(rating); // **** SET THE RATING ****
            feedbackModel.setSubmittedAt(LocalDateTime.now());

            feedbackService.saveFeedback(feedbackModel);

            System.out.println("✅ Feedback (Rating: " + rating + ") saved successfully for user: " + email);
            return ResponseEntity.ok(Map.of("message", "Feedback submitted successfully"));
        } catch (Exception e) {
            System.err.println("❌ Error saving feedback: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to save feedback: " + e.getMessage()));
        }
    }
    @GetMapping("/admin/feedback/all")
    public ResponseEntity<List<FeedbackDto>> getAllFeedbackForAdmin() {
        // TODO: Add a security check here for admin role if implemented
        // if (!isAdmin()) {
        //     return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        // }
        try {
            List<FeedbackDto> feedbackList = feedbackService.getAllFeedback();
            return ResponseEntity.ok(feedbackList);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    @GetMapping("/admin/reports/tickets")
    public ResponseEntity<TicketReportDto> getTicketReport(
            @RequestParam LocalDate date,
            @RequestParam(defaultValue = "ALL") String statusFilter) {

        try {
            TicketReportDto report = userService.generateTicketReport(date, statusFilter);
            return ResponseEntity.ok(report);
        } catch (Exception e) {
            System.err.println("❌ Error generating report: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(null);
        }
    }
}

/*    getAllUsers() - Lines 32-34

    getUserById() - Lines 37-41

    getUserByEmail() - Lines 44-60

    getUsersByServiceType() - Lines 63-65

    getUserByCustomerNumber() - Lines 68-72

    register() - Lines 74-89

    updateUser() - Lines 92-99

    deleteUser() - Lines 102-109

    healthCheck() - Lines 112-114

    login() - Lines 116-130

    assignQueue() - Lines 132-150

    cancelTicket() - Lines 152-166

    searchUsers() - Lines 168-174

    updateServiceStatus() - Lines 177-189

    getActiveCustomers() - Lines 192-194

    getActiveCustomersByServiceType() - Lines 197-199

    rollbackRegistration() - Lines 202-220*/
