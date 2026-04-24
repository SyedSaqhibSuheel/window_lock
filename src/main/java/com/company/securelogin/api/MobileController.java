package com.company.securelogin.api;

import com.company.securelogin.model.LoginChallenge;
import com.company.securelogin.service.SecureLoginService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/mobile")
public class MobileController {
    private final SecureLoginService service;

    public MobileController(SecureLoginService service) {
        this.service = service;
    }

    @PostMapping("/challenges/{challengeId}/decision")
    public LoginChallenge decideChallenge(
            @PathVariable String challengeId,
            @Valid @RequestBody Requests.DecideChallengeRequest request
    ) {
        return service.decideChallenge(challengeId, request);
    }
}
