package com.bankcore.dto;

import jakarta.validation.constraints.DecimalMin;
import java.math.BigDecimal;

public record CreateAccountRequest(
        @DecimalMin(value = "0.00", message = "Initial deposit cannot be negative")
        BigDecimal initialDeposit
) {}
