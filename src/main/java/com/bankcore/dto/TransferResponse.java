package com.bankcore.dto;

public record TransferResponse(
        TransactionResponse debitTransaction,
        TransactionResponse creditTransaction
) {}
