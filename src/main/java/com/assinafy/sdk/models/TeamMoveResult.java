package com.assinafy.sdk.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Counts returned when moving the contents of a team.
 *
 * @param documents number of documents moved
 * @param envelopes number of envelopes moved
 * @param templates number of templates moved, or null if omitted
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TeamMoveResult(
        @JsonProperty("documents") Integer documents,
        @JsonProperty("envelopes") Integer envelopes,
        @JsonProperty("templates") Integer templates) {

    /**
     * Creates counts without a template count.
     * @param documents number of documents moved
     * @param envelopes number of envelopes moved
     */
    public TeamMoveResult(Integer documents, Integer envelopes) {
        this(documents, envelopes, null);
    }
}
