package com.bankcore.dto;

import java.math.BigDecimal;

public record AdminDashboardResponse(
        long totalCustomers,
        long totalAccounts,
        BigDecimal totalBankDeposits,
        BigDecimal totalTransactionVolume,
        long totalTransactions
) {}
