package com.bankcore.dto;

import com.bankcore.entity.TransactionStatus;
import com.bankcore.entity.TransactionType;
import java.math.BigDecimal;
import java.time.Instant;

public record TransactionResponse(
        Long id,
        String referenceId,
        String accountNumber,
        String counterpartyAccountNumber,
        TransactionType transactionType,
        BigDecimal amount,
        BigDecimal balanceAfter,
        TransactionStatus status,
        String description,
        Instant createdAt
) {}
