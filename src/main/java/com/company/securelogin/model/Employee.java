package com.company.securelogin.model;

import java.time.Instant;

public record Employee(
        String id,
        String email,
        String displayName,
        EmployeeStatus status,
        Instant createdAt,
        Instant revokedAt
) {
    public Employee revoke(Instant now) {
        return new Employee(id, email, displayName, EmployeeStatus.REVOKED, createdAt, now);
    }

    public Employee reactivate() {
        return new Employee(id, email, displayName, EmployeeStatus.ACTIVE, createdAt, null);
    }
}
