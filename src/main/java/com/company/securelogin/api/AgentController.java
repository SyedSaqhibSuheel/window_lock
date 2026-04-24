package com.company.securelogin.api;

import com.company.securelogin.model.Device;
import com.company.securelogin.model.LoginChallenge;
import com.company.securelogin.service.SecureLoginService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/agent")
public class AgentController {
    private final SecureLoginService service;

    public AgentController(SecureLoginService service) {
        this.service = service;
    }

    @PostMapping("/devices/{deviceId}/heartbeat")
    public Device heartbeat(@PathVariable String deviceId) {
        return service.heartbeat(deviceId);
    }

    @PostMapping("/challenges")
    public LoginChallenge createChallenge(@Valid @RequestBody Requests.CreateChallengeRequest request) {
        return service.createChallenge(request);
    }

    @GetMapping("/challenges/{challengeId}")
    public LoginChallenge challenge(@PathVariable String challengeId) {
        return service.challenge(challengeId);
    }
}
