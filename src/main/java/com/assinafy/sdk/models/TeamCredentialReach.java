package com.assinafy.sdk.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Which existing credentials can see every team in a workspace.
 *
 * @param userId member ID, only present when adding members
 * @param apiKey whether the member's API key sees every team, false if absent
 * @param oauthGrants active integration grants
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TeamCredentialReach(
        @JsonProperty("user_id") String userId,
        @JsonProperty("api_key") Boolean apiKey,
        @JsonProperty("oauth_grants") List<Grant> oauthGrants) {
    /**
     * Team access for one active grant.
     * @param id grant ID
     * @param client application name, possibly null
     * @param workspaceWide whether this grant sees every team
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Grant(String id, String client, @JsonProperty("workspace_wide") Boolean workspaceWide) {}
}
