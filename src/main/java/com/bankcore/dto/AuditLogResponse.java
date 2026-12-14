package com.bankcore.dto;

import java.time.Instant;

public record AuditLogResponse(
        Long id,
        String userEmail,
        String action,
        String entityType,
        String entityId,
        String details,
        Instant createdAt
) {}
