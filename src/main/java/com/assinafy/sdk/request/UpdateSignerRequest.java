package com.assinafy.sdk.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Request payload for updating a signer. An empty email or WhatsApp number clears that field;
 * null leaves it unchanged.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UpdateSignerRequest {

    @JsonProperty("cancel_previous_links")
    private Boolean cancelPreviousLinks;

    /** {@return whether to replace links already sent to the previous email or number that open without a code, or null to omit} */
    public Boolean getCancelPreviousLinks() { return cancelPreviousLinks; }

    /**
     * Sets {@code cancel_previous_links}. True cannot be combined with clearing the email or number.
     * @param value whether to replace links already sent to the previous email or number that open without a code, or null to omit
     */
    public void setCancelPreviousLinks(Boolean value) { cancelPreviousLinks = value; }

    @JsonProperty("full_name")
    private String fullName;

    @JsonProperty("email")
    private String email;

    @JsonProperty("whatsapp_phone_number")
    private String whatsappPhoneNumber;

    @JsonProperty("government_id")
    private String governmentId;

    /**
     * Creates an empty signer-update request.
     */
    public UpdateSignerRequest() {}

    /**
     * Creates a builder for a signer-update request.
     *
     * @return a new builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Returns the full name.
     *
     * @return the full name
     */
    public String getFullName() { return fullName; }

    /**
     * Sets the full name.
     *
     * @param fullName the full name
     */
    public void setFullName(String fullName) { this.fullName = fullName; }

    /**
     * Returns the email address.
     *
     * @return the email address
     */
    public String getEmail() { return email; }

    /**
     * Sets the email address.
     *
     * @param email the email address, empty to clear, or null to leave unchanged
     */
    public void setEmail(String email) { this.email = email; }

    /**
     * Returns the WhatsApp phone number.
     *
     * @return the WhatsApp phone number
     */
    public String getWhatsappPhoneNumber() { return whatsappPhoneNumber; }

    /**
     * Sets the WhatsApp phone number.
     *
     * @param whatsappPhoneNumber E.164 phone number with the leading {@code +} (the SDK rejects a
     *                            number without it, although the API reads one as Brazilian), empty
     *                            to clear, or null to leave unchanged
     */
    public void setWhatsappPhoneNumber(String whatsappPhoneNumber) { this.whatsappPhoneNumber = whatsappPhoneNumber; }

    /**
     * Returns the government ID.
     *
     * @return the government ID
     */
    public String getGovernmentId() { return governmentId; }

    /**
     * Sets the government ID.
     *
     * @param governmentId the government ID
     */
    public void setGovernmentId(String governmentId) { this.governmentId = governmentId; }

    /**
     * @deprecated Use {@link #getGovernmentId()}; the API wire field is {@code government_id}.
     *
     * @return the CPF or CNPJ
     */
    @Deprecated
    @JsonIgnore
    public String getCpf() { return governmentId; }

    /**
     * @deprecated Use {@link #setGovernmentId(String)}.
     *
     * @param cpf the CPF or CNPJ
     */
    @Deprecated
    @JsonIgnore
    public void setCpf(String cpf) { this.governmentId = cpf; }

    /**
     * Builder for {@link UpdateSignerRequest}.
     */
    public static final class Builder {
        private final UpdateSignerRequest req = new UpdateSignerRequest();

        /**
         * Sets {@code cancel_previous_links}. True cannot be combined with clearing the email or number.
         * @param value whether to replace links already sent to the previous email or number that open without a code, or null to omit
         * @return this builder
         */
        public Builder cancelPreviousLinks(Boolean value) { req.setCancelPreviousLinks(value); return this; }

        /** Creates an empty builder. */
        public Builder() {}

        /**
         * Sets the full name for the object being built.
         *
         * @param fullName the full name
         * @return this builder
         */
        public Builder fullName(String fullName) { req.setFullName(fullName); return this; }

        /**
         * Sets the email address for the object being built.
         *
         * @param email the email address, empty to clear, or null to leave unchanged
         * @return this builder
         */
        public Builder email(String email) { req.setEmail(email); return this; }

        /**
         * Sets the WhatsApp phone number for the object being built.
         *
         * @param phone E.164 phone number with the leading {@code +} (the SDK rejects a number
         *              without it, although the API reads one as Brazilian), empty to clear, or null
         *              to leave unchanged
         * @return this builder
         */
        public Builder whatsappPhoneNumber(String phone) { req.setWhatsappPhoneNumber(phone); return this; }

        /**
         * Sets the government ID for the object being built.
         *
         * @param governmentId the government ID
         * @return this builder
         */
        public Builder governmentId(String governmentId) { req.setGovernmentId(governmentId); return this; }

        /**
         * @deprecated Use {@link #governmentId(String)}.
         *
         * @param cpf the CPF or CNPJ
         * @return this builder
         */
        @Deprecated
        public Builder cpf(String cpf) { req.setCpf(cpf); return this; }

        /**
         * Builds the configured signer-update request.
         *
         * @return the configured signer-update request
         */
        public UpdateSignerRequest build() { return req; }
    }
}
