package org.boda.server.controller;

import jakarta.validation.Valid;
import org.boda.server.model.userDataModel;
import org.boda.server.requests.AuthRequest;
import org.boda.server.requests.UserRegistrationRequest;
import org.boda.server.services.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/users")
@CrossOrigin(origins = "*")
public class userDataController {
    // ✅ Inject PasswordEncoder
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private UserService userService;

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

    // Get user by email
    @GetMapping("/email/{email}")
    public ResponseEntity<userDataModel> getUserByEmail(@PathVariable String email) {
        return userService.getUserByEmail(email)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Get users by service type
    @GetMapping("/service/{serviceType}")
    public ResponseEntity<List<userDataModel>> getUsersByServiceType(@PathVariable String serviceType) {
        return ResponseEntity.ok(userService.getUsersByServiceType(serviceType));
    }

    // Get user by customer number
    @GetMapping("/customer/{customerNumber}")
    public ResponseEntity<userDataModel> getUserByCustomerNumber(@PathVariable Integer customerNumber) {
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

            // Pass the entity to the service
            userDataModel saved = userService.registerUser(request); // ✅ Pass 'user', not 'request'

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
        // getUserByEmail returns Optional<userDataModel>
        Optional<userDataModel> userOpt = userService.getUserByEmail(request.getEmail()); // ✅ getEmail() not getemail()

        // Check if user exists
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(401).body(Map.of("error", "Invalid credentials"));
        }

        userDataModel user = userOpt.get(); // ✅ Safe after isEmpty() check

        // Validate password
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            return ResponseEntity.status(401).body(Map.of("error", "Invalid credentials"));
        }

        return ResponseEntity.ok(user);
    }

    @PostMapping("/assign-queue")
    public ResponseEntity<?> assignQueue(@RequestBody Map<String, String> request) {
        String email = request.get("email");
        String serviceType = request.get("serviceType");

        try {
            userDataModel updatedUser = userService.assignQueue(email, serviceType);
            return ResponseEntity.ok(updatedUser);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/cancel-ticket")
    public ResponseEntity<?> cancelTicket(@RequestBody Map<String, String> request) {
        String email = request.get("email");
        userDataModel user = userService.cancelTicket(email);
        return ResponseEntity.ok(user);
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



}