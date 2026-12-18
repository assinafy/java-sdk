package com.assinafy.sdk.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Retention setting for finished workspace documents.
 *
 * @param period calendar period in months, or null if disabled
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record DocumentRetentionSetting(@JsonProperty("period") String period) {}
