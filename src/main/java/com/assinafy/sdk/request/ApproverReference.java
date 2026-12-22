package com.assinafy.sdk.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * A workspace contact who reviews the document before signing starts.
 * Approval adds no signature. The signer capacity {@code Approve} still requires one.
 *
 * @param id workspace contact ID, distinct from all signers and other reviewers
 * @param verificationMethod {@code Email}, {@code Whatsapp}, or null for the server default (Email)
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApproverReference(String id, @JsonProperty("verification_method") String verificationMethod) {}
