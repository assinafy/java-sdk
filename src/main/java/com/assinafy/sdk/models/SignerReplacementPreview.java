package com.assinafy.sdk.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.util.List;

/**
 * Scope of a pending signer change, shared by sender replacement and participant handoff.
 *
 * @param documents affected documents in confirmation order, each with an ID and nullable name
 * @param channels required contact channels (Email or Whatsapp)
 * @param credits invitation cost, including zero
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record SignerReplacementPreview(List<Document> documents, List<String> channels, BigDecimal credits) {}
