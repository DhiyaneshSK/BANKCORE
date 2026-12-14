package com.bankcore.service;

import com.bankcore.dto.AccountResponse;
import com.bankcore.dto.CreateAccountRequest;
import com.bankcore.dto.DashboardSummaryResponse;
import com.bankcore.dto.TransactionResponse;
import com.bankcore.entity.Account;
import com.bankcore.entity.AccountStatus;
import com.bankcore.entity.AccountType;
import com.bankcore.entity.Customer;
import com.bankcore.entity.Transaction;
import com.bankcore.entity.TransactionStatus;
import com.bankcore.entity.TransactionType;
import com.bankcore.exception.ResourceNotFoundException;
import com.bankcore.repository.AccountRepository;
import com.bankcore.repository.TransactionRepository;
import com.bankcore.util.ReferenceGenerator;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final CustomerService customerService;
    private final AuditService auditService;

    public AccountService(
            AccountRepository accountRepository,
            TransactionRepository transactionRepository,
            CustomerService customerService,
            AuditService auditService
    ) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.customerService = customerService;
        this.auditService = auditService;
    }

    @Transactional
    public AccountResponse createSavingsAccount(String email, CreateAccountRequest request) {
        Customer customer = customerService.getCustomerByEmail(email);
        BigDecimal initialDeposit = (request != null && request.initialDeposit() != null)
                ? request.initialDeposit().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        Account account = new Account();
        account.setCustomer(customer);
        account.setAccountNumber(generateUniqueAccountNumber());
        account.setAccountType(AccountType.SAVINGS);
        account.setBalance(initialDeposit);
        account.setStatus(AccountStatus.ACTIVE);
        account = accountRepository.save(account);

        if (initialDeposit.compareTo(BigDecimal.ZERO) > 0) {
            Transaction tx = new Transaction();
            tx.setReferenceId(ReferenceGenerator.generateTransactionRef());
            tx.setAccount(account);
            tx.setTransactionType(TransactionType.DEPOSIT);
            tx.setAmount(initialDeposit);
            tx.setBalanceAfter(initialDeposit);
            tx.setStatus(TransactionStatus.SUCCESS);
            tx.setDescription("Opening deposit");
            transactionRepository.save(tx);
        }

        auditService.log(customer.getUser(), "ACCOUNT_CREATED", "ACCOUNT",
                account.getAccountNumber(), "Opened savings account with balance " + initialDeposit);

        return toResponse(account);
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> getMyAccounts(String email) {
        Customer customer = customerService.getCustomerByEmail(email);
        return accountRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId())
                .stream()
                .map(AccountService::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AccountResponse getMyAccountById(String email, Long accountId) {
        Customer customer = customerService.getCustomerByEmail(email);
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found: " + accountId));

        if (!account.getCustomer().getId().equals(customer.getId())) {
            throw new AccessDeniedException("You are not authorized to access this account");
        }
        return toResponse(account);
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse getDashboardSummary(String email) {
        Customer customer = customerService.getCustomerByEmail(email);
        List<AccountResponse> accounts = accountRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId())
                .stream()
                .map(AccountService::toResponse)
                .toList();

        BigDecimal totalBalance = accountRepository.sumBalanceByCustomerId(customer.getId());

        Instant thirtyDaysAgo = Instant.now().minus(30, ChronoUnit.DAYS);
        BigDecimal monthlyIncome = BigDecimal.ZERO;
        BigDecimal monthlyExpense = BigDecimal.ZERO;

        for (Object[] row : transactionRepository.summarizeByTypeForCustomerSince(customer.getId(), thirtyDaysAgo)) {
            TransactionType type = (TransactionType) row[0];
            BigDecimal sum = (BigDecimal) row[1];
            if (type == TransactionType.DEPOSIT || type == TransactionType.TRANSFER_IN) {
                monthlyIncome = monthlyIncome.add(sum);
            } else {
                monthlyExpense = monthlyExpense.add(sum);
            }
        }

        List<TransactionResponse> recent = transactionRepository
                .searchCustomerTransactions(customer.getId(), null, null, null, null, null)
                .stream()
                .limit(8)
                .map(TransactionService::toResponse)
                .toList();

        return new DashboardSummaryResponse(
                customer.getFullName(),
                customer.getUser().getEmail(),
                totalBalance,
                accounts,
                monthlyIncome,
                monthlyExpense,
                recent
        );
    }

    private String generateUniqueAccountNumber() {
        String candidate;
        do {
            candidate = ReferenceGenerator.generateAccountNumber();
        } while (accountRepository.existsByAccountNumber(candidate));
        return candidate;
    }

    public static AccountResponse toResponse(Account a) {
        return new AccountResponse(
                a.getId(),
                a.getAccountNumber(),
                a.getAccountType(),
                a.getBalance(),
                a.getStatus(),
                a.getCreatedAt()
        );
    }
}
