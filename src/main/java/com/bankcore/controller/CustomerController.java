package com.bankcore.controller;

import com.bankcore.dto.CustomerProfileResponse;
import com.bankcore.dto.UpdateProfileRequest;
import com.bankcore.service.CustomerService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customer")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping("/profile")
    public CustomerProfileResponse getProfile(Authentication auth) {
        return customerService.getProfile(auth.getName());
    }

    @PutMapping("/profile")
    public CustomerProfileResponse updateProfile(
            Authentication auth,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        return customerService.updateProfile(auth.getName(), request);
    }
}
