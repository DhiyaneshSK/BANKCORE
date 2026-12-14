package com.bankcore.config;

import com.bankcore.entity.Account;
import com.bankcore.entity.AccountStatus;
import com.bankcore.entity.AccountType;
import com.bankcore.entity.Beneficiary;
import com.bankcore.entity.Customer;
import com.bankcore.entity.Role;
import com.bankcore.entity.Transaction;
import com.bankcore.entity.TransactionStatus;
import com.bankcore.entity.TransactionType;
import com.bankcore.entity.User;
import com.bankcore.repository.AccountRepository;
import com.bankcore.repository.BeneficiaryRepository;
import com.bankcore.repository.CustomerRepository;
import com.bankcore.repository.TransactionRepository;
import com.bankcore.repository.UserRepository;
import com.bankcore.util.ReferenceGenerator;
import java.math.BigDecimal;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Idempotently seeds demo ADMIN and CUSTOMER accounts on an empty database
 * so the application can be explored immediately after startup.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final BeneficiaryRepository beneficiaryRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(
            UserRepository userRepository,
            CustomerRepository customerRepository,
            AccountRepository accountRepository,
            TransactionRepository transactionRepository,
            BeneficiaryRepository beneficiaryRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.beneficiaryRepository = beneficiaryRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        // 1. Admin User
        User admin = new User();
        admin.setEmail("admin@bankcore.com");
        admin.setPasswordHash(passwordEncoder.encode("Admin@123"));
        admin.setRole(Role.ADMIN);
        admin.setEnabled(true);
        userRepository.save(admin);

        // 2. Demo Customer: Alice
        Customer alice = createCustomerWithAccount(
                "alice@bankcore.com", "Alice@123", "Alice Sharma", "+91-9876543210", "Bengaluru, India",
                "BC1000000001", new BigDecimal("25000.00")
        );

        // 3. Demo Customer: Bob
        Customer bob = createCustomerWithAccount(
                "bob@bankcore.com", "Bob@123", "Bob Verma", "+91-9876501234", "Mumbai, India",
                "BC1000000002", new BigDecimal("12500.00")
        );

        // 4. Sample Beneficiary for Alice -> Bob
        Beneficiary beneficiary = new Beneficiary();
        beneficiary.setCustomer(alice);
        beneficiary.setNickname("Bob Verma (Savings)");
        beneficiary.setAccountNumber("BC1000000002");
        beneficiary.setBankName("BankCore");
        beneficiaryRepository.save(beneficiary);

        // 5. Sample Withdrawal for Alice so dashboard chart has both Income & Expense
        Account aliceAcc = accountRepository.findByAccountNumber("BC1000000001").orElseThrow();
        BigDecimal withdrawAmt = new BigDecimal("3500.00");
        aliceAcc.setBalance(aliceAcc.getBalance().subtract(withdrawAmt));
        accountRepository.save(aliceAcc);

        Transaction wTx = new Transaction();
        wTx.setReferenceId(ReferenceGenerator.generateTransactionRef());
        wTx.setAccount(aliceAcc);
        wTx.setTransactionType(TransactionType.WITHDRAWAL);
        wTx.setAmount(withdrawAmt);
        wTx.setBalanceAfter(aliceAcc.getBalance());
        wTx.setStatus(TransactionStatus.SUCCESS);
        wTx.setDescription("ATM Cash Withdrawal");
        transactionRepository.save(wTx);
    }

    private Customer createCustomerWithAccount(
            String email,
            String rawPassword,
            String fullName,
            String phone,
            String address,
            String accountNumber,
            BigDecimal openingBalance
    ) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setRole(Role.CUSTOMER);
        user.setEnabled(true);
        user = userRepository.save(user);

        Customer customer = new Customer();
        customer.setUser(user);
        customer.setFullName(fullName);
        customer.setPhone(phone);
        customer.setAddress(address);
        customer = customerRepository.save(customer);

        Account account = new Account();
        account.setCustomer(customer);
        account.setAccountNumber(accountNumber);
        account.setAccountType(AccountType.SAVINGS);
        account.setBalance(openingBalance);
        account.setStatus(AccountStatus.ACTIVE);
        account = accountRepository.save(account);

        Transaction depositTx = new Transaction();
        depositTx.setReferenceId(ReferenceGenerator.generateTransactionRef());
        depositTx.setAccount(account);
        depositTx.setTransactionType(TransactionType.DEPOSIT);
        depositTx.setAmount(openingBalance);
        depositTx.setBalanceAfter(openingBalance);
        depositTx.setStatus(TransactionStatus.SUCCESS);
        depositTx.setDescription("Opening Salary Deposit");
        transactionRepository.save(depositTx);

        return customer;
    }
}
