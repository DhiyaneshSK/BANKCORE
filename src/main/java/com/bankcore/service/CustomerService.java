package com.bankcore.service;

import com.bankcore.dto.CustomerProfileResponse;
import com.bankcore.dto.UpdateProfileRequest;
import com.bankcore.entity.Customer;
import com.bankcore.exception.ResourceNotFoundException;
import com.bankcore.repository.CustomerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final AuditService auditService;

    public CustomerService(CustomerRepository customerRepository, AuditService auditService) {
        this.customerRepository = customerRepository;
        this.auditService = auditService;
    }

    public Customer getCustomerByEmail(String email) {
        return customerRepository.findByUserEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found for: " + email));
    }

    public CustomerProfileResponse getProfile(String email) {
        Customer customer = getCustomerByEmail(email);
        return new CustomerProfileResponse(
                customer.getId(),
                customer.getFullName(),
                customer.getUser().getEmail(),
                customer.getPhone(),
                customer.getAddress()
        );
    }

    @Transactional
    public CustomerProfileResponse updateProfile(String email, UpdateProfileRequest request) {
        Customer customer = getCustomerByEmail(email);
        customer.setFullName(request.fullName().trim());
        customer.setPhone(request.phone().trim());
        customer.setAddress(request.address() == null ? null : request.address().trim());
        customerRepository.save(customer);

        auditService.log(customer.getUser(), "PROFILE_UPDATED", "CUSTOMER",
                customer.getId().toString(), "Updated customer profile");

        return new CustomerProfileResponse(
                customer.getId(),
                customer.getFullName(),
                customer.getUser().getEmail(),
                customer.getPhone(),
                customer.getAddress()
        );
    }
}
