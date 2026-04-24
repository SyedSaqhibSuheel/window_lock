package com.company.securelogin.model;

import java.time.Instant;
import java.util.Map;

public record AuditEvent(
        String id,
        Instant occurredAt,
        String type,
        String actor,
        Map<String, Object> details
) {
}
