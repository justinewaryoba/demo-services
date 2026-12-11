package com.nmb.bancassurance.customers.controllers;

import com.nmb.bancassurance.customers.dtos.request.GroupLifeOnboardingRequest;
import com.nmb.bancassurance.customers.dtos.response.GroupLifeOnboardingResponse;
import com.nmb.bancassurance.customers.services.GroupLifeOnboardingService;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/customers/group-life/onboarding")
public class GroupLifeOnboardingController {
    private final GroupLifeOnboardingService onboardingService;

    @PostMapping
    public APIResponder<GroupLifeOnboardingResponse> onboard(
            @Valid @RequestBody GroupLifeOnboardingRequest request) {
        return onboardingService.onboard(request);
    }
}
