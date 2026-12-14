package com.bankcore.dto;

import com.bankcore.entity.Role;

public record AuthResponse(
        String token,
        String email,
        String fullName,
        Role role
) {}
