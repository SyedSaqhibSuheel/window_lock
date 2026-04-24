package com.company.securelogin.model;

import java.time.Instant;

public record LoginChallenge(
        String id,
        String employeeId,
        String laptopDeviceId,
        String phoneDeviceId,
        String nonce,
        ChallengeStatus status,
        Instant createdAt,
        Instant expiresAt,
        Instant decidedAt
) {
    public LoginChallenge withStatus(ChallengeStatus newStatus, Instant now) {
        return new LoginChallenge(id, employeeId, laptopDeviceId, phoneDeviceId, nonce, newStatus, createdAt, expiresAt, now);
    }
}
