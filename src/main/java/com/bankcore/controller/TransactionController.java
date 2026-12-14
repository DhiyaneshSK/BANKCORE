package com.bankcore.controller;

import com.bankcore.dto.DepositRequest;
import com.bankcore.dto.TransactionResponse;
import com.bankcore.dto.TransferRequest;
import com.bankcore.dto.TransferResponse;
import com.bankcore.dto.WithdrawRequest;
import com.bankcore.entity.TransactionType;
import com.bankcore.service.TransactionService;
import jakarta.validation.Valid;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @PostMapping("/deposit")
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResponse deposit(Authentication auth, @Valid @RequestBody DepositRequest request) {
        return transactionService.deposit(auth.getName(), request);
    }

    @PostMapping("/withdraw")
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResponse withdraw(Authentication auth, @Valid @RequestBody WithdrawRequest request) {
        return transactionService.withdraw(auth.getName(), request);
    }

    @PostMapping("/transfer")
    @ResponseStatus(HttpStatus.CREATED)
    public TransferResponse transfer(Authentication auth, @Valid @RequestBody TransferRequest request) {
        return transactionService.transfer(auth.getName(), request);
    }

    @GetMapping
    public List<TransactionResponse> listTransactions(
            Authentication auth,
            @RequestParam(required = false) Long accountId,
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) String referenceId
    ) {
        Instant from = fromDate == null ? null : fromDate.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant to = toDate == null ? null : toDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        return transactionService.getMyTransactions(auth.getName(), accountId, type, from, to, referenceId);
    }

    @GetMapping("/{referenceId}")
    public TransactionResponse getByReferenceId(Authentication auth, @PathVariable String referenceId) {
        return transactionService.getByReferenceId(auth.getName(), referenceId);
    }
}
