package com.assinafy.sdk.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Contact address of a workspace owner or company.
 *
 * @param line1 street
 * @param line2 address complement
 * @param houseNumber building number
 * @param neighborhood district
 * @param city city
 * @param state state
 * @param postalCode postal code
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AccountIdentityAddress(
        @JsonProperty("line1") String line1,
        @JsonProperty("line2") String line2,
        @JsonProperty("house_number") String houseNumber,
        @JsonProperty("neighborhood") String neighborhood,
        @JsonProperty("city") String city,
        @JsonProperty("state") String state,
        @JsonProperty("postal_code") String postalCode) {
    /** {@return a summary without personal details} */
    @Override
    public String toString() { return "AccountIdentityAddress[redacted]"; }
}
