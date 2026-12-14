package com.bankcore.dto;

import com.bankcore.entity.AccountStatus;
import com.bankcore.entity.AccountType;
import java.math.BigDecimal;
import java.time.Instant;

public record AccountResponse(
        Long id,
        String accountNumber,
        AccountType accountType,
        BigDecimal balance,
        AccountStatus status,
        Instant createdAt
) {}
