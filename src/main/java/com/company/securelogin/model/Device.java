package com.company.securelogin.model;

import java.time.Instant;

public record Device(
        String id,
        String employeeId,
        DeviceType type,
        String name,
        String publicKey,
        DeviceStatus status,
        Instant enrolledAt,
        Instant lastSeenAt
) {
    public Device seen(Instant now) {
        return new Device(id, employeeId, type, name, publicKey, status, enrolledAt, now);
    }

    public Device withStatus(DeviceStatus newStatus) {
        return new Device(id, employeeId, type, name, publicKey, newStatus, enrolledAt, lastSeenAt);
    }
}
