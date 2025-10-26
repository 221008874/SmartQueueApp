package org.boda.server.services;

import org.boda.server.model.EmployeeDataModel;
import org.boda.server.model.Role;
import org.boda.server.repository.EmployeeRepository;
import org.boda.server.requests.EmployeeRegistrationRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

// EmployeeService.java
@Service
public class EmployeeService {
    @Autowired
    private EmployeeRepository employeeRepo;
    @Autowired private PasswordEncoder passwordEncoder;


    // ✅ Add this method\

    public boolean checkAdminExists() {
        return employeeRepo.existsByRole(Role.ADMIN);
    }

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

    public List<EmployeeDataModel> findByRole(Role role) {
        return employeeRepo.findByRole(role);
    }

    public List<EmployeeDataModel> findActiveTellers() {
        return employeeRepo.findByRole(Role.TELLER);
    }

    public void deleteEmployee(Long id) {
        employeeRepo.deleteById(id);
    }

    public EmployeeDataModel updateEmployee(Long id, EmployeeDataModel employeeDetails) {
        Optional<EmployeeDataModel> optionalEmployee = employeeRepo.findById(id);

        if (optionalEmployee.isPresent()) {
            EmployeeDataModel employee = optionalEmployee.get();

            // Update fields if provided
            if (employeeDetails.getName() != null) {
                employee.setName(employeeDetails.getName());
            }
            if (employeeDetails.getEmail() != null) {
                employee.setEmail(employeeDetails.getEmail());
            }
            if (employeeDetails.getPassword() != null) {
                employee.setPassword(employeeDetails.getPassword());
            }
            if (employeeDetails.getRole() != null) {
                employee.setRole(employeeDetails.getRole());
            }
            if (employeeDetails.getServiceType() != null) {
                employee.setServiceType(employeeDetails.getServiceType());
            }

            return employeeRepo.save(employee);
        }
        throw new RuntimeException("Employee not found with id: " + id);
    }

    public Optional<EmployeeDataModel> findById(Long id) {
        return employeeRepo.findById(id);
    }

    public List<EmployeeDataModel> findAll() {
        return employeeRepo.findAll();
    }
}