package com.nmb.bancassurance.customers.services;

import com.nmb.bancassurance.customers.dtos.request.GroupLifeOnboardingRequest;
import com.nmb.bancassurance.customers.dtos.response.GroupLifeOnboardingResponse;
import com.nmb.bancassurance.shared.dtos.APIResponder;

public interface GroupLifeOnboardingService {
    APIResponder<GroupLifeOnboardingResponse> onboard(GroupLifeOnboardingRequest request);
}
