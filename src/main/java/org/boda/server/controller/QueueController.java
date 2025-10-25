package org.boda.server.controller;
import org.boda.server.model.EmployeeDataModel;
import org.boda.server.model.userDataModel;
import org.boda.server.services.EmployeeService;
import org.boda.server.services.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// QueueController.java
@RestController
@RequestMapping("/api/employee/queue")
public class QueueController {
    @Autowired
    private EmployeeService employeeService;
    @Autowired private UserService customerService; // For customer operations

    @GetMapping("/my-queue")
    public ResponseEntity<List<userDataModel>> getMyQueue(Authentication auth) {
        String email = auth.getName();
        EmployeeDataModel teller = employeeService.findByEmail(email);
        List<userDataModel> queue = customerService.getQueueByService(teller.getServiceType());
        return ResponseEntity.ok(queue);
    }
}