package com.company.securelogin.api;

import com.company.securelogin.model.DeviceType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public final class Requests {
    private Requests() {
    }

    public record CreateEmployeeRequest(
            @Email @NotBlank String email,
            @NotBlank String displayName
    ) {
    }

    public record EnrollDeviceRequest(
            @NotBlank String employeeId,
            @NotNull DeviceType type,
            @NotBlank String name,
            @NotBlank String publicKey
    ) {
    }

    public record CreateChallengeRequest(
            @NotBlank String employeeId,
            @NotBlank String laptopDeviceId,
            @NotBlank String phoneDeviceId
    ) {
    }

    public record DecideChallengeRequest(
            @NotBlank String phoneDeviceId,
            boolean approved,
            String signedNonce
    ) {
    }
}
