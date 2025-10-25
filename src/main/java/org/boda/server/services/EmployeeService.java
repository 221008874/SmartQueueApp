package org.boda.server.services;

import org.boda.server.model.EmployeeDataModel;
import org.boda.server.repository.EmployeeRepository;
import org.boda.server.requests.EmployeeRegistrationRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

// EmployeeService.java
@Service
public class EmployeeService {
    @Autowired
    private EmployeeRepository employeeRepo;
    @Autowired private PasswordEncoder passwordEncoder;


    // ✅ Add this method
    public EmployeeDataModel findByEmail(String email) {
        return employeeRepo.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Employee not found"));
    }

    public EmployeeDataModel register(EmployeeRegistrationRequest req) {
        if (employeeRepo.existsByEmail(req.getEmail())) {
            throw new RuntimeException("Email already exists");
        }
        EmployeeDataModel emp = new EmployeeDataModel();
        emp.setName(req.getName());
        emp.setEmail(req.getEmail());
        emp.setPassword(passwordEncoder.encode(req.getPassword()));
        emp.setRole(req.getRole());
        emp.setServiceType(req.getServiceType());
        return employeeRepo.save(emp);
    }

    public EmployeeDataModel login(String email, String password) {
        EmployeeDataModel emp = employeeRepo.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Invalid credentials"));
        if (!passwordEncoder.matches(password, emp.getPassword())) {
            throw new RuntimeException("Invalid credentials");
        }
        return emp;
    }
}