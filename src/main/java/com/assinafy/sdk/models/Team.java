package com.assinafy.sdk.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Workspace team. Owners retain access regardless of visibility.
 *
 * @param id team ID
 * @param name display name
 * @param visibility {@code team} for all members or {@code sender} for the sender alone
 * @param memberIds workspace user IDs
 * @param createdAt creation timestamp
 * @param updatedAt last update timestamp
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Team(
        @JsonProperty("id") String id,
        @JsonProperty("name") String name,
        @JsonProperty("visibility") String visibility,
        @JsonProperty("member_ids") List<String> memberIds,
        @JsonProperty("created_at") String createdAt,
        @JsonProperty("updated_at") String updatedAt) {}
