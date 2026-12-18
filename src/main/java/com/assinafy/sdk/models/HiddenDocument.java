package com.assinafy.sdk.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * A document hidden by retention that an owner can still restore.
 *
 * @param id document ID
 * @param name document name, possibly null
 * @param hiddenOn hiding date (YYYY-MM-DD)
 * @param erasesOn scheduled erasure date (YYYY-MM-DD), deferred while the plan is ineligible
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record HiddenDocument(
        @JsonProperty("id") String id,
        @JsonProperty("name") String name,
        @JsonProperty("hidden_on") String hiddenOn,
        @JsonProperty("erases_on") String erasesOn) {}
