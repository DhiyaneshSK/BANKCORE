package com.bankcore.service;

import com.bankcore.dto.DepositRequest;
import com.bankcore.dto.TransactionResponse;
import com.bankcore.dto.TransferRequest;
import com.bankcore.dto.TransferResponse;
import com.bankcore.dto.WithdrawRequest;
import com.bankcore.entity.Account;
import com.bankcore.entity.AccountStatus;
import com.bankcore.entity.Customer;
import com.bankcore.entity.Transaction;
import com.bankcore.entity.TransactionStatus;
import com.bankcore.entity.TransactionType;
import com.bankcore.exception.BadRequestException;
import com.bankcore.exception.InsufficientBalanceException;
import com.bankcore.exception.ResourceNotFoundException;
import com.bankcore.repository.AccountRepository;
import com.bankcore.repository.TransactionRepository;
import com.bankcore.util.ReferenceGenerator;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransactionService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final CustomerService customerService;
    private final AuditService auditService;

    public TransactionService(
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
    public TransactionResponse deposit(String email, DepositRequest request) {
        Customer customer = customerService.getCustomerByEmail(email);
        BigDecimal amount = normalizePositiveAmount(request.amount(), "Deposit");

        Account account = accountRepository.findByAccountNumberForUpdate(request.accountNumber().trim())
                .orElseThrow(() -> new ResourceNotFoundException("Account not found: " + request.accountNumber()));

        verifyOwnership(account, customer);
        verifyActive(account);

        BigDecimal newBalance = account.getBalance().add(amount);
        account.setBalance(newBalance);
        accountRepository.save(account);

        Transaction tx = recordTransaction(
                account,
                null,
                TransactionType.DEPOSIT,
                amount,
                newBalance,
                request.description() == null || request.description().isBlank()
                        ? "Cash / Online Deposit"
                        : request.description().trim()
        );

        auditService.log(customer.getUser(), "DEPOSIT", "ACCOUNT",
                account.getAccountNumber(), "Deposited " + amount + " ref=" + tx.getReferenceId());

        return toResponse(tx);
    }

    @Transactional
    public TransactionResponse withdraw(String email, WithdrawRequest request) {
        Customer customer = customerService.getCustomerByEmail(email);
        BigDecimal amount = normalizePositiveAmount(request.amount(), "Withdrawal");

        Account account = accountRepository.findByAccountNumberForUpdate(request.accountNumber().trim())
                .orElseThrow(() -> new ResourceNotFoundException("Account not found: " + request.accountNumber()));

        verifyOwnership(account, customer);
        verifyActive(account);

        if (account.getBalance().compareTo(amount) < 0) {
            throw new InsufficientBalanceException(
                    "Insufficient balance. Available: " + account.getBalance() + ", Requested: " + amount);
        }

        BigDecimal newBalance = account.getBalance().subtract(amount);
        account.setBalance(newBalance);
        accountRepository.save(account);

        Transaction tx = recordTransaction(
                account,
                null,
                TransactionType.WITHDRAWAL,
                amount,
                newBalance,
                request.description() == null || request.description().isBlank()
                        ? "ATM / Branch Withdrawal"
                        : request.description().trim()
        );

        auditService.log(customer.getUser(), "WITHDRAWAL", "ACCOUNT",
                account.getAccountNumber(), "Withdrew " + amount + " ref=" + tx.getReferenceId());

        return toResponse(tx);
    }

    @Transactional
    public TransferResponse transfer(String email, TransferRequest request) {
        Customer customer = customerService.getCustomerByEmail(email);
        String fromAccNum = request.fromAccountNumber().trim();
        String toAccNum = request.toAccountNumber().trim();

        if (fromAccNum.equals(toAccNum)) {
            throw new BadRequestException("Cannot transfer funds to the same account");
        }

        BigDecimal amount = normalizePositiveAmount(request.amount(), "Transfer");

        // Lock both accounts in deterministic lexicographical order to prevent database deadlocks
        Account firstLocked;
        Account secondLocked;
        if (fromAccNum.compareTo(toAccNum) < 0) {
            firstLocked = lockAccount(fromAccNum);
            secondLocked = lockAccount(toAccNum);
        } else {
            secondLocked = lockAccount(toAccNum);
            firstLocked = lockAccount(fromAccNum);
        }

        Account source = fromAccNum.equals(firstLocked.getAccountNumber()) ? firstLocked : secondLocked;
        Account destination = toAccNum.equals(firstLocked.getAccountNumber()) ? firstLocked : secondLocked;

        verifyOwnership(source, customer);
        verifyActive(source);
        verifyActive(destination);

        if (source.getBalance().compareTo(amount) < 0) {
            throw new InsufficientBalanceException(
                    "Insufficient balance. Available: " + source.getBalance() + ", Requested: " + amount);
        }

        BigDecimal sourceNewBalance = source.getBalance().subtract(amount);
        BigDecimal destNewBalance = destination.getBalance().add(amount);

        source.setBalance(sourceNewBalance);
        destination.setBalance(destNewBalance);
        accountRepository.save(source);
        accountRepository.save(destination);

        String desc = (request.description() == null || request.description().isBlank())
                ? "Fund Transfer"
                : request.description().trim();

        Transaction debitTx = recordTransaction(
                source, destination.getAccountNumber(), TransactionType.TRANSFER_OUT, amount, sourceNewBalance, desc);
        Transaction creditTx = recordTransaction(
                destination, source.getAccountNumber(), TransactionType.TRANSFER_IN, amount, destNewBalance, desc);

        auditService.log(customer.getUser(), "TRANSFER", "ACCOUNT", source.getAccountNumber(),
                "Transferred " + amount + " to " + destination.getAccountNumber() + " ref=" + debitTx.getReferenceId());

        return new TransferResponse(toResponse(debitTx), toResponse(creditTx));
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> getMyTransactions(
            String email,
            Long accountId,
            TransactionType type,
            Instant fromDate,
            Instant toDate,
            String referenceId
    ) {
        Customer customer = customerService.getCustomerByEmail(email);
        return transactionRepository
                .searchCustomerTransactions(customer.getId(), accountId, type, fromDate, toDate, referenceId)
                .stream()
                .map(TransactionService::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public TransactionResponse getByReferenceId(String email, String referenceId) {
        Customer customer = customerService.getCustomerByEmail(email);
        Transaction tx = transactionRepository.findByReferenceId(referenceId.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found: " + referenceId));

        if (!tx.getAccount().getCustomer().getId().equals(customer.getId())) {
            throw new AccessDeniedException("You are not authorized to view this transaction");
        }
        return toResponse(tx);
    }

    private Account lockAccount(String accountNumber) {
        return accountRepository.findByAccountNumberForUpdate(accountNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found: " + accountNumber));
    }

    private Transaction recordTransaction(
            Account account,
            String counterpartyAccountNumber,
            TransactionType type,
            BigDecimal amount,
            BigDecimal balanceAfter,
            String description
    ) {
        Transaction tx = new Transaction();
        tx.setReferenceId(ReferenceGenerator.generateTransactionRef());
        tx.setAccount(account);
        tx.setCounterpartyAccountNumber(counterpartyAccountNumber);
        tx.setTransactionType(type);
        tx.setAmount(amount);
        tx.setBalanceAfter(balanceAfter);
        tx.setStatus(TransactionStatus.SUCCESS);
        tx.setDescription(description);
        return transactionRepository.save(tx);
    }

    private static BigDecimal normalizePositiveAmount(BigDecimal amount, String label) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException(label + " amount must be greater than 0");
        }
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    private static void verifyOwnership(Account account, Customer customer) {
        if (!account.getCustomer().getId().equals(customer.getId())) {
            throw new AccessDeniedException("You are not authorized to operate on account: " + account.getAccountNumber());
        }
    }

    private static void verifyActive(Account account) {
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new BadRequestException("Account " + account.getAccountNumber() + " is not ACTIVE");
        }
    }

    public static TransactionResponse toResponse(Transaction t) {
        return new TransactionResponse(
                t.getId(),
                t.getReferenceId(),
                t.getAccount().getAccountNumber(),
                t.getCounterpartyAccountNumber(),
                t.getTransactionType(),
                t.getAmount(),
                t.getBalanceAfter(),
                t.getStatus(),
                t.getDescription(),
                t.getCreatedAt()
        );
    }
}
