package com.assinafy.sdk.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.List;

/** Request for POST /accounts/{accountId}/envelopes and /envelopes/estimate-cost. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CreateEnvelopeRequest {
    @JsonProperty("hide_signers")
    private Boolean hideSigners;

    /** {@return whether signers are hidden from each other on a paid plan, or null to omit} */
    public Boolean getHideSigners() { return hideSigners; }

    /**
     * Sets {@code hide_signers}. Not available with a digital certificate signer.
     * @param value whether signers are hidden from each other on a paid plan, or null to omit
     */
    public void setHideSigners(Boolean value) { hideSigners = value; }

    @JsonProperty("hide_signer_count")
    private Boolean hideSignerCount;

    /** {@return whether signers are also not told how many they are, or null to omit; true requires hidden signers} */
    public Boolean getHideSignerCount() { return hideSignerCount; }

    /**
     * Sets {@code hide_signer_count}. Not available with a digital certificate signer.
     * @param value whether signers are also not told how many they are, or null to omit; true requires hidden signers
     */
    public void setHideSignerCount(Boolean value) { hideSignerCount = value; }

    @JsonProperty("require_signature_image")
    private Boolean requireSignatureImage;

    /** {@return whether a stored signature image is required, or null to omit the option} */
    public Boolean getRequireSignatureImage() { return requireSignatureImage; }

    /**
     * Requires a signature image for virtual signing, except with a digital certificate.
     * @param value true to require an image, false for normal signing, or null to omit
     */
    public void setRequireSignatureImage(Boolean value) { requireSignatureImage = value; }

    @JsonProperty("allow_handoff")
    private Boolean allowHandoff;

    /** {@return whether eligible signers can transfer once on a paid plan, or null to omit} */
    public Boolean getAllowHandoff() { return allowHandoff; }

    /**
     * Sets {@code allow_handoff}.
     * @param value whether eligible signers can transfer once on a paid plan, or null to omit
     */
    public void setAllowHandoff(Boolean value) { allowHandoff = value; }

    /** Creates an empty request. */
    public CreateEnvelopeRequest() {}

    /** {@return a new builder} */
    public static Builder builder() { return new Builder(); }

    @JsonProperty("name")
    private String name;

    /** Envelope name, 1 to 255 characters, without a less-than sign.
     * @return the name value, or null when absent
     */
    public String getName() { return name; }

    /** Sets name.
     * @param value the name value
     */
    public void setName(String value) { name = value; }

    @JsonProperty("message")
    private String message;

    /** Optional invitation message.
     * @return the message value, or null when absent
     */
    public String getMessage() { return message; }

    /** Sets message.
     * @param value the message value
     */
    public void setMessage(String value) { message = value; }

    @JsonProperty("signers")
    private List<SignerReference> signers;

    /** One to twenty unique existing signers; steps are not supported.
     * @return the signers value, or null when absent
     */
    public List<SignerReference> getSigners() { return signers; }

    /** Sets signers.
     * @param value the signers value
     */
    public void setSigners(List<SignerReference> value) { signers = value; }

    @JsonProperty("documents")
    private List<EnvelopeDocumentRequest> documents;

    /** One to twenty processed unassigned documents in envelope order.
     * @return the documents value, or null when absent
     */
    public List<EnvelopeDocumentRequest> getDocuments() { return documents; }

    /** Sets documents.
     * @param value the documents value
     */
    public void setDocuments(List<EnvelopeDocumentRequest> value) { documents = value; }

    @JsonProperty("max_total_credits")
    private BigDecimal maxTotalCredits;

    /** Nonnegative cost ceiling; ignored when estimating.
     * @return the max_total_credits value, or null when absent
     */
    public BigDecimal getMaxTotalCredits() { return maxTotalCredits; }

    /** Sets max_total_credits.
     * @param value the max_total_credits value
     */
    public void setMaxTotalCredits(BigDecimal value) { maxTotalCredits = value; }

    @JsonProperty("reminder")
    private String reminder;

    /** Automatic e-mail reminder cadence for the envelope.
     * @return {@code daily}, {@code weekly}, or {@code null} when disabled
     */
    public String getReminder() { return reminder; }

    /** Sets the automatic e-mail reminder cadence.
     * @param value {@code daily}, {@code weekly}, or {@code null} to disable reminders
     */
    public void setReminder(String value) { reminder = value; }

    /** Builder for CreateEnvelopeRequest. */
    public static final class Builder {
        private final CreateEnvelopeRequest request = new CreateEnvelopeRequest();

        /**
         * Sets {@code hide_signers}. Not available with a digital certificate signer.
         * @param value whether signers are hidden from each other on a paid plan, or null to omit
         * @return this builder
         */
        public Builder hideSigners(Boolean value) { request.setHideSigners(value); return this; }

        /**
         * Sets {@code hide_signer_count}. Not available with a digital certificate signer.
         * @param value whether signers are also not told how many they are, or null to omit; true requires hidden signers
         * @return this builder
         */
        public Builder hideSignerCount(Boolean value) { request.setHideSignerCount(value); return this; }

        /**
         * Requires a signature image for virtual signing, except with a digital certificate.
         * @param value true to require an image, false for normal signing, or null to omit
         * @return this builder
         */
        public Builder requireSignatureImage(Boolean value) { request.setRequireSignatureImage(value); return this; }

        /**
         * Sets {@code allow_handoff}.
         * @param value whether eligible signers can transfer once on a paid plan, or null to omit
         * @return this builder
         */
        public Builder allowHandoff(Boolean value) { request.setAllowHandoff(value); return this; }
        /** Creates an empty builder. */
        public Builder() {}
        /** Sets name.
         * @param value the name value
         * @return this builder
         */
        public Builder name(String value) { request.setName(value); return this; }
        /** Sets message.
         * @param value the message value
         * @return this builder
         */
        public Builder message(String value) { request.setMessage(value); return this; }
        /** Sets signers.
         * @param value the signers value
         * @return this builder
         */
        public Builder signers(List<SignerReference> value) { request.setSigners(value); return this; }
        /** Sets documents.
         * @param value the documents value
         * @return this builder
         */
        public Builder documents(List<EnvelopeDocumentRequest> value) { request.setDocuments(value); return this; }
        /** Sets max_total_credits.
         * @param value the max_total_credits value
         * @return this builder
         */
        public Builder maxTotalCredits(BigDecimal value) { request.setMaxTotalCredits(value); return this; }
        /** Sets the automatic e-mail reminder cadence.
         * @param value {@code daily}, {@code weekly}, or {@code null} to disable reminders
         * @return this builder
         */
        public Builder reminder(String value) { request.setReminder(value); return this; }
        /** {@return the configured request} */
        public CreateEnvelopeRequest build() { return request; }
    }
}
