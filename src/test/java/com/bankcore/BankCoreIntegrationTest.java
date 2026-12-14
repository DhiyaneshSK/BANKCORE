package com.bankcore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bankcore.dto.AccountResponse;
import com.bankcore.dto.AuthResponse;
import com.bankcore.dto.CreateAccountRequest;
import com.bankcore.dto.DepositRequest;
import com.bankcore.dto.LoginRequest;
import com.bankcore.dto.RegisterRequest;
import com.bankcore.dto.TransactionResponse;
import com.bankcore.dto.TransferRequest;
import com.bankcore.dto.TransferResponse;
import com.bankcore.dto.WithdrawRequest;
import com.bankcore.entity.Role;
import com.bankcore.exception.InsufficientBalanceException;
import com.bankcore.exception.ResourceNotFoundException;
import com.bankcore.repository.AccountRepository;
import com.bankcore.service.AccountService;
import com.bankcore.service.AuthService;
import com.bankcore.service.TransactionService;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BankCoreIntegrationTest {

    @Autowired private AuthService authService;
    @Autowired private AccountService accountService;
    @Autowired private TransactionService transactionService;
    @Autowired private AccountRepository accountRepository;
    @Autowired private MockMvc mockMvc;

    @Test
    void registrationAndLogin_generatesJwtAndOpeningAccount() {
        String email = "testuser_" + System.nanoTime() + "@bankcore.com";
        AuthResponse reg = authService.register(new RegisterRequest(
                "Test User", email, "Secret@123", "+91-9999900001", "Delhi"));

        assertNotNull(reg.token());
        assertEquals(Role.CUSTOMER, reg.role());

        AuthResponse login = authService.login(new LoginRequest(email, "Secret@123"));
        assertNotNull(login.token());

        List<AccountResponse> accounts = accountService.getMyAccounts(email);
        assertEquals(1, accounts.size());
        assertEquals(new BigDecimal("0.00"), accounts.getFirst().balance());
    }

    @Test
    void depositWithdrawAndInsufficientBalance() {
        String email = "ops_" + System.nanoTime() + "@bankcore.com";
        authService.register(new RegisterRequest("Ops User", email, "Secret@123", "+91-9999900002", "Pune"));
        String accNum = accountService.getMyAccounts(email).getFirst().accountNumber();

        TransactionResponse dep = transactionService.deposit(
                email, new DepositRequest(accNum, new BigDecimal("5000.00"), "Salary"));
        assertEquals(new BigDecimal("5000.00"), dep.balanceAfter());
        assertTrue(dep.referenceId().startsWith("TXN-"));

        TransactionResponse wit = transactionService.withdraw(
                email, new WithdrawRequest(accNum, new BigDecimal("1200.00"), "ATM"));
        assertEquals(new BigDecimal("3800.00"), wit.balanceAfter());

        assertThrows(InsufficientBalanceException.class, () ->
                transactionService.withdraw(email, new WithdrawRequest(accNum, new BigDecimal("4000.00"), "Overdraw")));
    }

    @Test
    void fundTransfer_atomicSuccessAndRollbackOnFailure() {
        String senderEmail = "sender_" + System.nanoTime() + "@bankcore.com";
        String receiverEmail = "receiver_" + System.nanoTime() + "@bankcore.com";
        authService.register(new RegisterRequest("Sender", senderEmail, "Secret@123", "+91-9999900003", "Chennai"));
        authService.register(new RegisterRequest("Receiver", receiverEmail, "Secret@123", "+91-9999900004", "Kochi"));

        String senderAcc = accountService.getMyAccounts(senderEmail).getFirst().accountNumber();
        String receiverAcc = accountService.getMyAccounts(receiverEmail).getFirst().accountNumber();
        assertNotEquals(senderAcc, receiverAcc);

        transactionService.deposit(senderEmail, new DepositRequest(senderAcc, new BigDecimal("2000.00"), "Seed"));

        TransferResponse transfer = transactionService.transfer(
                senderEmail, new TransferRequest(senderAcc, receiverAcc, new BigDecimal("750.00"), "Rent"));
        assertEquals(new BigDecimal("1250.00"), transfer.debitTransaction().balanceAfter());
        assertEquals(new BigDecimal("750.00"), transfer.creditTransaction().balanceAfter());

        // Failed transfer to non-existent account must roll back and leave sender balance at 1250.00
        assertThrows(ResourceNotFoundException.class, () ->
                transactionService.transfer(senderEmail, new TransferRequest(senderAcc, "BC0000000000", new BigDecimal("100.00"), "Bad")));
        assertEquals(new BigDecimal("1250.00"),
                accountRepository.findByAccountNumber(senderAcc).orElseThrow().getBalance());
    }

    @Test
    void authorization_preventsCrossCustomerAccessAndAdminRoutesForCustomers() throws Exception {
        String emailA = "usera_" + System.nanoTime() + "@bankcore.com";
        String emailB = "userb_" + System.nanoTime() + "@bankcore.com";
        AuthResponse authA = authService.register(new RegisterRequest("User A", emailA, "Secret@123", "+91-1111111111", null));
        authService.register(new RegisterRequest("User B", emailB, "Secret@123", "+91-2222222222", null));

        AccountResponse accB = accountService.getMyAccounts(emailB).getFirst();

        // User A cannot view User B's account
        assertThrows(AccessDeniedException.class, () ->
                accountService.getMyAccountById(emailA, accB.id()));

        // Customer JWT cannot access Admin endpoint
        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer " + authA.token()))
                .andExpect(status().isForbidden());

        // Admin JWT can access Admin endpoint
        AuthResponse adminAuth = authService.login(new LoginRequest("admin@bankcore.com", "Admin@123"));
        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer " + adminAuth.token()))
                .andExpect(status().isOk());
    }

    @Test
    void concurrentWithdrawals_neverAllowNegativeBalance() throws InterruptedException {
        String email = "conc_" + System.nanoTime() + "@bankcore.com";
        authService.register(new RegisterRequest("Conc User", email, "Secret@123", "+91-3333333333", null));
        AccountResponse acc = accountService.createSavingsAccount(email, new CreateAccountRequest(new BigDecimal("1000.00")));

        int threads = 5;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        AtomicInteger successes = new AtomicInteger();

        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                ready.countDown();
                try {
                    start.await();
                    transactionService.withdraw(email, new WithdrawRequest(acc.accountNumber(), new BigDecimal("300.00"), "Concurrent"));
                    successes.incrementAndGet();
                } catch (Exception ignored) {
                } finally {
                    done.countDown();
                }
            });
        }

        ready.await();
        start.countDown();
        done.await();
        pool.shutdown();

        // With 1000.00 balance and 300.00 withdrawals, at most 3 can succeed (leaving 100.00)
        assertEquals(3, successes.get());
        BigDecimal finalBalance = accountRepository.findByAccountNumber(acc.accountNumber()).orElseThrow().getBalance();
        assertEquals(new BigDecimal("100.00"), finalBalance);
    }
}
