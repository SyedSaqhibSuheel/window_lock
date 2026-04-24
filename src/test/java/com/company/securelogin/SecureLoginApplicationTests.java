package com.company.securelogin;

import com.company.securelogin.api.Requests.CreateChallengeRequest;
import com.company.securelogin.api.Requests.DecideChallengeRequest;
import com.company.securelogin.model.ChallengeStatus;
import com.company.securelogin.model.Device;
import com.company.securelogin.model.DeviceType;
import com.company.securelogin.model.Employee;
import com.company.securelogin.model.LoginChallenge;
import com.company.securelogin.service.SecureLoginService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class SecureLoginApplicationTests {
    @Autowired
    private SecureLoginService service;

    @Test
    void phoneCanApproveLaptopLoginChallenge() {
        Employee employee = service.employees().getFirst();
        Device laptop = service.devices().stream()
                .filter(device -> device.employeeId().equals(employee.id()))
                .filter(device -> device.type() == DeviceType.LAPTOP)
                .findFirst()
                .orElseThrow();
        Device phone = service.devices().stream()
                .filter(device -> device.employeeId().equals(employee.id()))
                .filter(device -> device.type() == DeviceType.PHONE)
                .findFirst()
                .orElseThrow();

        LoginChallenge challenge = service.createChallenge(new CreateChallengeRequest(employee.id(), laptop.id(), phone.id()));
        LoginChallenge approved = service.decideChallenge(
                challenge.id(),
                new DecideChallengeRequest(phone.id(), true, "test-signature")
        );

        assertThat(approved.status()).isEqualTo(ChallengeStatus.APPROVED);
    }
}
