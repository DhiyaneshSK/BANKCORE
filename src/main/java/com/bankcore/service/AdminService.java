package com.bankcore.service;

import com.bankcore.dto.AccountResponse;
import com.bankcore.dto.AdminCustomerSummary;
import com.bankcore.dto.AdminDashboardResponse;
import com.bankcore.dto.AuditLogResponse;
import com.bankcore.dto.TransactionResponse;
import com.bankcore.entity.Account;
import com.bankcore.entity.AccountStatus;
import com.bankcore.entity.TransactionType;
import com.bankcore.entity.User;
import com.bankcore.exception.ResourceNotFoundException;
import com.bankcore.repository.AccountRepository;
import com.bankcore.repository.AuditLogRepository;
import com.bankcore.repository.CustomerRepository;
import com.bankcore.repository.TransactionRepository;
import com.bankcore.repository.UserRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminService {

    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public AdminService(
            CustomerRepository customerRepository,
            AccountRepository accountRepository,
            TransactionRepository transactionRepository,
            AuditLogRepository auditLogRepository,
            UserRepository userRepository,
            AuditService auditService
    ) {
        this.customerRepository = customerRepository;
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public AdminDashboardResponse getDashboard() {
        return new AdminDashboardResponse(
                customerRepository.count(),
                accountRepository.count(),
                accountRepository.sumAllBalances(),
                transactionRepository.sumTotalTransactionVolume(),
                transactionRepository.count()
        );
    }

    @Transactional(readOnly = true)
    public List<AdminCustomerSummary> listCustomers(String query) {
        return customerRepository.searchCustomers(query).stream()
                .map(c -> {
                    List<AccountResponse> accounts = accountRepository
                            .findByCustomerIdOrderByCreatedAtDesc(c.getId())
                            .stream()
                            .map(AccountService::toResponse)
                            .toList();
                    return new AdminCustomerSummary(
                            c.getId(),
                            c.getFullName(),
                            c.getUser().getEmail(),
                            c.getPhone(),
                            c.getAddress(),
                            c.getCreatedAt(),
                            accounts
                    );
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> listAllTransactions(TransactionType type, String referenceId) {
        return transactionRepository.searchAllTransactions(type, referenceId).stream()
                .map(TransactionService::toResponse)
                .toList();
    }

    @Transactional
    public AccountResponse updateAccountStatus(String adminEmail, Long accountId, AccountStatus status) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found: " + accountId));
        account.setStatus(status);
        account = accountRepository.save(account);

        User admin = userRepository.findByEmailIgnoreCase(adminEmail).orElse(null);
        auditService.log(admin, "ACCOUNT_STATUS_CHANGED", "ACCOUNT",
                account.getAccountNumber(), "Status set to " + status.name());

        return AccountService.toResponse(account);
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> listAuditLogs() {
        return auditLogRepository.findRecentWithUser().stream()
                .limit(50)
                .map(a -> new AuditLogResponse(
                        a.getId(),
                        a.getUser() == null ? "SYSTEM" : a.getUser().getEmail(),
                        a.getAction(),
                        a.getEntityType(),
                        a.getEntityId(),
                        a.getDetails(),
                        a.getCreatedAt()
                ))
                .toList();
    }
}
