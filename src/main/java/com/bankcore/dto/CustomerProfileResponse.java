package com.bankcore.dto;

public record CustomerProfileResponse(
        Long id,
        String fullName,
        String email,
        String phone,
        String address
) {}
