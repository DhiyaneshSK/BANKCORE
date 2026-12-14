package com.bankcore.service;

import com.bankcore.dto.AuthResponse;
import com.bankcore.dto.LoginRequest;
import com.bankcore.dto.RegisterRequest;
import com.bankcore.entity.Account;
import com.bankcore.entity.AccountStatus;
import com.bankcore.entity.AccountType;
import com.bankcore.entity.Customer;
import com.bankcore.entity.Role;
import com.bankcore.entity.User;
import com.bankcore.exception.ConflictException;
import com.bankcore.repository.AccountRepository;
import com.bankcore.repository.CustomerRepository;
import com.bankcore.repository.UserRepository;
import com.bankcore.security.JwtService;
import com.bankcore.util.ReferenceGenerator;
import java.math.BigDecimal;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final AuditService auditService;

    public AuthService(
            UserRepository userRepository,
            CustomerRepository customerRepository,
            AccountRepository accountRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            AuditService auditService
    ) {
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.auditService = auditService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists");
        }

        User user = new User();
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.CUSTOMER);
        user.setEnabled(true);
        user = userRepository.save(user);

        Customer customer = new Customer();
        customer.setUser(user);
        customer.setFullName(request.fullName().trim());
        customer.setPhone(request.phone().trim());
        customer.setAddress(request.address() == null ? null : request.address().trim());
        customer = customerRepository.save(customer);

        // Automatically open a primary Savings Account for the new customer
        Account account = new Account();
        account.setCustomer(customer);
        account.setAccountNumber(generateUniqueAccountNumber());
        account.setAccountType(AccountType.SAVINGS);
        account.setBalance(BigDecimal.ZERO);
        account.setStatus(AccountStatus.ACTIVE);
        accountRepository.save(account);

        auditService.log(user, "CUSTOMER_REGISTERED", "CUSTOMER",
                customer.getId().toString(), "Registered customer and opened savings account " + account.getAccountNumber());

        String token = jwtService.generateToken(user.getEmail(), user.getRole());
        return new AuthResponse(token, user.getEmail(), customer.getFullName(), user.getRole());
    }

    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.password()));

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail).orElseThrow();
        String fullName = customerRepository.findByUserId(user.getId())
                .map(Customer::getFullName)
                .orElse("BankCore Admin");

        auditService.log(user, "USER_LOGIN", "USER", user.getId().toString(), "User logged in");

        String token = jwtService.generateToken(user.getEmail(), user.getRole());
        return new AuthResponse(token, user.getEmail(), fullName, user.getRole());
    }

    private String generateUniqueAccountNumber() {
        String candidate;
        do {
            candidate = ReferenceGenerator.generateAccountNumber();
        } while (accountRepository.existsByAccountNumber(candidate));
        return candidate;
    }
}
