package org.boda.server.services;

import org.boda.server.model.userDataModel;
import org.boda.server.repository.UserRepository;
import org.boda.server.requests.UserRegistrationRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class UserService {
     // ← This is what was missing!
    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public List<userDataModel> getAllUsers() {
        return userRepository.findAll();
    }

    public Optional<userDataModel> getUserById(Long id) {
        return userRepository.findById(id);
    }

    public Optional<userDataModel> getUserByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    public List<userDataModel> getUsersByServiceType(String serviceType) {
        return userRepository.findByServiceType(serviceType);
    }

    public Optional<userDataModel> getUserByCustomerNumber(Integer customerNumber) {
        return userRepository.findByCustomerNumber(customerNumber);
    }

    public userDataModel registerUser(UserRegistrationRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already exists");
        }
        if (userRepository.existsByPhoneNumber(request.getPhoneNumber())) {
            throw new RuntimeException("Phone number already exists");
        }

        userDataModel user = new userDataModel();
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setPhoneNumber(request.getPhoneNumber());
        // serviceType = null, customerNumber = null → allowed!

        return userRepository.save(user);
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
        if (!user.getCustomerNumber().equals(userDetails.getCustomerNumber()) &&
                userRepository.existsByCustomerNumber(userDetails.getCustomerNumber())) {
            throw new RuntimeException("Customer number already exists: " + userDetails.getCustomerNumber());
        }

        user.setName(userDetails.getName());
        user.setEmail(userDetails.getEmail());
        user.setServiceType(userDetails.getServiceType());
        user.setCustomerNumber(userDetails.getCustomerNumber());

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


    public userDataModel assignQueue(String email, String serviceType) {
        userDataModel user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // ✅ Prevent new ticket if already ACTIVE
        if ("ACTIVE".equals(user.getTicketStatus())) {
            throw new RuntimeException("You already have an active ticket. Please cancel it first.");
        }

        // Assign service type
        user.setServiceType(serviceType);

        // Generate next customer number
        int nextNumber = userRepository.findByServiceType(serviceType)
                .stream()
                .mapToInt(u -> u.getCustomerNumber() != null ? u.getCustomerNumber() : 0)
                .max()
                .orElse(0) + 1;

        user.setCustomerNumber(nextNumber);
        user.setTicketStatus("ACTIVE"); // ✅ Mark as active
        return userRepository.save(user);
    }

    public userDataModel cancelTicket(String email) {
        userDataModel user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!"ACTIVE".equals(user.getTicketStatus())) {
            throw new RuntimeException("No active ticket to cancel");
        }

        user.setTicketStatus("CANCELLED");
        // Optional: Clear serviceType and customerNumber
        // user.setServiceType(null);
        // user.setCustomerNumber(null);
        return userRepository.save(user);
    }

    // In UserService.java
    public List<userDataModel> getQueueByService(String serviceType) {
        return userRepository.findByServiceType(serviceType).stream()
                .filter(user -> "ACTIVE".equals(user.getTicketStatus()))
                .toList();
    }
    public List<userDataModel> searchUsers(String query) {
        return userRepository.searchUsers(query);
    }
}