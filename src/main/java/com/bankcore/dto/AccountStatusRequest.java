package com.bankcore.dto;

import com.bankcore.entity.AccountStatus;
import jakarta.validation.constraints.NotNull;

public record AccountStatusRequest(
        @NotNull(message = "Status is required") AccountStatus status
) {}
