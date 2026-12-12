package com.assinafy.sdk.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Result of adding workspace members to a team.
 *
 * @param team updated team
 * @param credentials access settings for the added members, empty for OAuth callers
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TeamMembersResult(
        @JsonProperty("team") Team team,
        @JsonProperty("credentials") List<TeamCredentialReach> credentials) {}
