package com.bankcore.controller;

import com.bankcore.dto.AccountResponse;
import com.bankcore.dto.CreateAccountRequest;
import com.bankcore.dto.DashboardSummaryResponse;
import com.bankcore.service.AccountService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping("/accounts")
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse createAccount(
            Authentication auth,
            @Valid @RequestBody(required = false) CreateAccountRequest request
    ) {
        return accountService.createSavingsAccount(auth.getName(), request);
    }

    @GetMapping("/accounts")
    public List<AccountResponse> getMyAccounts(Authentication auth) {
        return accountService.getMyAccounts(auth.getName());
    }

    @GetMapping("/accounts/{id}")
    public AccountResponse getAccountById(Authentication auth, @PathVariable Long id) {
        return accountService.getMyAccountById(auth.getName(), id);
    }

    @GetMapping("/dashboard")
    public DashboardSummaryResponse getDashboard(Authentication auth) {
        return accountService.getDashboardSummary(auth.getName());
    }
}
