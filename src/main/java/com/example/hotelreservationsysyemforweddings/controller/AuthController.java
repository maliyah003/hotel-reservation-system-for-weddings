package com.example.hotelreservationsysyemforweddings.controller;

import com.example.hotelreservationsysyemforweddings.model.Customer;
import com.example.hotelreservationsysyemforweddings.service.CustomerService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private CustomerService customerService;

    @PostMapping("/register")
    public ResponseEntity<?> registerCustomer(@Valid @RequestBody Customer customer) {
        try {
            if (customerService.findByEmail(customer.getEmail()).isPresent()) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", "Email already exists"));
            }
            Customer savedCustomer = customerService.registerCustomer(customer);
            return ResponseEntity.ok(Map.of("message", "Customer registered successfully", "customerId", savedCustomer.getId()));
        } catch (IllegalArgumentException e) {
            // Catches the password mismatch error from the service
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/status")
    public ResponseEntity<?> getAuthStatus(Principal principal) {
        if (principal != null) {
            Optional<Customer> customerOpt = customerService.findByEmail(principal.getName());
            if (customerOpt.isPresent()) {
                Customer customer = customerOpt.get();
                return ResponseEntity.ok(Map.of(
                        "isAuthenticated", true,
                        "name", customer.getName(),
                        "email", customer.getEmail(),
                        "phone", customer.getPhone() != null ? customer.getPhone() : ""
                ));
            }
        }
        return ResponseEntity.ok(Map.of("isAuthenticated", false));
    }
}