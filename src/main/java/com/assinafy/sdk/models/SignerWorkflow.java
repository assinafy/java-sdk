package com.assinafy.sdk.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Actions available to a verified participant.
 *
 * @param role {@code signer} or {@code approver}
 * @param handoff ordered scope and price, or null when transfer is unavailable
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record SignerWorkflow(String role, SignerReplacementPreview handoff) {}
