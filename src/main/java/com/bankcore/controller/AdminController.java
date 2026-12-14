package com.bankcore.controller;

import com.bankcore.dto.AccountResponse;
import com.bankcore.dto.AccountStatusRequest;
import com.bankcore.dto.AdminCustomerSummary;
import com.bankcore.dto.AdminDashboardResponse;
import com.bankcore.dto.AuditLogResponse;
import com.bankcore.dto.TransactionResponse;
import com.bankcore.entity.TransactionType;
import com.bankcore.service.AdminService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/dashboard")
    public AdminDashboardResponse getDashboard() {
        return adminService.getDashboard();
    }

    @GetMapping("/customers")
    public List<AdminCustomerSummary> listCustomers(@RequestParam(required = false) String query) {
        return adminService.listCustomers(query);
    }

    @GetMapping("/transactions")
    public List<TransactionResponse> listTransactions(
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) String referenceId
    ) {
        return adminService.listAllTransactions(type, referenceId);
    }

    @PatchMapping("/accounts/{accountId}/status")
    public AccountResponse updateAccountStatus(
            Authentication auth,
            @PathVariable Long accountId,
            @Valid @RequestBody AccountStatusRequest request
    ) {
        return adminService.updateAccountStatus(auth.getName(), accountId, request.status());
    }

    @GetMapping("/audit-logs")
    public List<AuditLogResponse> listAuditLogs() {
        return adminService.listAuditLogs();
    }
}
