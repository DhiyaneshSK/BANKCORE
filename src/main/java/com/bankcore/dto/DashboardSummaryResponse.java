package com.bankcore.dto;

import java.math.BigDecimal;
import java.util.List;

public record DashboardSummaryResponse(
        String fullName,
        String email,
        BigDecimal totalBalance,
        List<AccountResponse> accounts,
        BigDecimal monthlyIncome,
        BigDecimal monthlyExpense,
        List<TransactionResponse> recentTransactions
) {}
