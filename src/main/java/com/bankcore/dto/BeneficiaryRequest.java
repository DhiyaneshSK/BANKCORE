package com.bankcore.dto;

import jakarta.validation.constraints.NotBlank;

public record BeneficiaryRequest(
        @NotBlank(message = "Nickname is required") String nickname,
        @NotBlank(message = "Account number is required") String accountNumber
) {}
