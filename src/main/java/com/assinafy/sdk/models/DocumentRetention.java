package com.assinafy.sdk.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Retention state for one document.
 *
 * @param deletesOn announced hiding date (YYYY-MM-DD), or null if none
 * @param kept whether the document is permanently exempt
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record DocumentRetention(
        @JsonProperty("deletes_on") String deletesOn,
        @JsonProperty("kept") Boolean kept) {}
