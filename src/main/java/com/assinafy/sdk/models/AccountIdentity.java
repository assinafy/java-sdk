package com.assinafy.sdk.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Workspace identity. All fields are nullable before the first save.
 *
 * @param id identity ID
 * @param name personal or trading name
 * @param taxpayerId CPF or CNPJ
 * @param phoneNumber contact phone
 * @param email contact email
 * @param municipalInscription municipal registration
 * @param stateInscription state registration
 * @param company legal company name
 * @param address contact address
 * @param createdAt creation timestamp
 * @param updatedAt last update timestamp
 * @param resource resource type when returned, otherwise null
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AccountIdentity(
        @JsonProperty("id") String id,
        @JsonProperty("name") String name,
        @JsonProperty("taxpayer_id") String taxpayerId,
        @JsonProperty("phone_number") String phoneNumber,
        @JsonProperty("email") String email,
        @JsonProperty("municipal_inscription") String municipalInscription,
        @JsonProperty("state_inscription") String stateInscription,
        @JsonProperty("company") String company,
        @JsonProperty("address") AccountIdentityAddress address,
        @JsonProperty("created_at") String createdAt,
        @JsonProperty("updated_at") String updatedAt,
        @JsonProperty("resource") String resource) {

    /**
     * Creates a response without a resource type.
     * @param id identity ID
     * @param name personal or trading name
     * @param taxpayerId CPF or CNPJ
     * @param phoneNumber contact phone
     * @param email contact email
     * @param municipalInscription municipal registration
     * @param stateInscription state registration
     * @param company legal company name
     * @param address contact address
     * @param createdAt creation timestamp
     * @param updatedAt last update timestamp
     */
    public AccountIdentity(String id,
            String name,
            String taxpayerId,
            String phoneNumber,
            String email,
            String municipalInscription,
            String stateInscription,
            String company,
            AccountIdentityAddress address,
            String createdAt,
            String updatedAt) {
        this(id, name, taxpayerId, phoneNumber, email, municipalInscription,
                stateInscription, company, address, createdAt, updatedAt, null);
    }

    /** {@return a summary without personal details} */
    @Override
    public String toString() { return "AccountIdentity[redacted]"; }
}
