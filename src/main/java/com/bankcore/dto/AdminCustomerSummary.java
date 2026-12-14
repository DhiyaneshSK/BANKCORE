package com.bankcore.dto;

import java.time.Instant;
import java.util.List;

public record AdminCustomerSummary(
        Long customerId,
        String fullName,
        String email,
        String phone,
        String address,
        Instant createdAt,
        List<AccountResponse> accounts
) {}
