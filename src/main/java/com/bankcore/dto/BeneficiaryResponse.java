package com.bankcore.dto;

import java.time.Instant;

public record BeneficiaryResponse(
        Long id,
        String nickname,
        String accountNumber,
        String bankName,
        Instant createdAt
) {}
