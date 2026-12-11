package com.nmb.bancassurance.customers.events.dtos;

public record PolicyClaimEventPayload(
        Long customerId,
        String claimNumber,
        Long policyHolderDeathProofFileId) { }
