package com.assinafy.sdk.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.List;

/**
 * Request payload for creating a document assignment.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CreateAssignmentRequest {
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

    @JsonProperty("approvers")
    private List<ApproverReference> approvers;

    /** {@return distinct reviewers who must all approve before signing on a paid plan, or null to omit} */
    public List<ApproverReference> getApprovers() { return approvers; }

    /**
     * Sets {@code approvers}.
     * @param value distinct reviewers who must all approve before signing on a paid plan, or null to omit
     */
    public void setApprovers(List<ApproverReference> value) { approvers = value; }

    @JsonProperty("allow_handoff")
    private Boolean allowHandoff;

    /** {@return whether eligible signers can transfer once on a paid plan, or null to omit} */
    public Boolean getAllowHandoff() { return allowHandoff; }

    /**
     * Sets {@code allow_handoff}.
     * @param value whether eligible signers can transfer once on a paid plan, or null to omit
     */
    public void setAllowHandoff(Boolean value) { allowHandoff = value; }

    @JsonProperty("require_scroll_to_end")
    private Boolean requireScrollToEnd;

    /** {@return whether each signer must scroll to the end before signing (null omits the option)} */
    public Boolean getRequireScrollToEnd() { return requireScrollToEnd; }

    /**
     * Sets whether each signer must scroll to the end before signing (null omits the option).
     * @param value whether each signer must scroll to the end before signing (null omits the option)
     */
    public void setRequireScrollToEnd(Boolean value) { requireScrollToEnd = value; }

    @JsonProperty("method")
    private String method;

    @JsonProperty("signers")
    private List<SignerReference> signers;

    @JsonProperty("message")
    private String message;

    @JsonProperty("expires_at")
    private String expiresAt;

    @JsonProperty("copy_receiver_ids")
    private List<String> copyReceivers;

    @JsonProperty("entries")
    private List<Object> entries;

    @JsonProperty("reminder")
    private String reminder;

    /**
     * Creates an empty assignment-creation request.
     */
    public CreateAssignmentRequest() {}

    /**
     * Creates a builder for an assignment-creation request.
     *
     * @return a new builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Returns the method.
     *
     * @return the method
     */
    public String getMethod() { return method; }

    /**
     * Sets the method.
     *
     * @param method the method
     */
    public void setMethod(String method) { this.method = method; }

    /**
     * Returns the signers.
     *
     * @return the signers
     */
    public List<SignerReference> getSigners() { return signers; }

    /**
     * Sets the signers.
     *
     * @param signers the signers
     */
    public void setSigners(List<SignerReference> signers) { this.signers = signers; }

    /**
     * Returns the message.
     *
     * @return the message
     */
    public String getMessage() { return message; }

    /**
     * Sets the message.
     *
     * @param message the message
     */
    public void setMessage(String message) { this.message = message; }

    /**
     * Returns the expiration timestamp.
     *
     * @return the expiration timestamp
     */
    public String getExpiresAt() { return expiresAt; }

    /**
     * Sets the expiration timestamp.
     *
     * @param expiresAt ISO-8601 date or date-time at least one hour ahead
     */
    public void setExpiresAt(String expiresAt) { this.expiresAt = expiresAt; }

    /**
     * Returns the copy recipients (workspace signer IDs).
     *
     * @return the copy recipients (workspace signer IDs)
     */
    public List<String> getCopyReceivers() { return copyReceivers; }

    /**
     * Sets the copy recipients (workspace signer IDs).
     *
     * @param copyReceivers the copy recipients (workspace signer IDs)
     */
    public void setCopyReceivers(List<String> copyReceivers) { this.copyReceivers = copyReceivers; }

    /**
     * Returns the entries.
     *
     * @return the entries
     */
    public List<Object> getEntries() { return entries; }

    /**
     * Sets the entries.
     *
     * @param entries the entries
     */
    public void setEntries(List<Object> entries) { this.entries = entries; }

    /**
     * Returns the automatic e-mail reminder cadence.
     *
     * @return {@code daily}, {@code weekly}, or {@code null} when disabled
     */
    public String getReminder() { return reminder; }

    /**
     * Sets the automatic e-mail reminder cadence.
     *
     * @param reminder {@code daily}, {@code weekly}, or {@code null} to disable reminders
     */
    public void setReminder(String reminder) { this.reminder = reminder; }

    /**
     * Builder for {@link CreateAssignmentRequest}.
     */
    public static final class Builder {
        /** Sets max_total_credits.
         * @param value the max_total_credits value
         * @return this builder
         */
        public Builder maxTotalCredits(BigDecimal value) { req.setMaxTotalCredits(value); return this; }

        private final CreateAssignmentRequest req = new CreateAssignmentRequest();

        /**
         * Sets {@code hide_signers}. Not available with a digital certificate signer.
         * @param value whether signers are hidden from each other on a paid plan, or null to omit
         * @return this builder
         */
        public Builder hideSigners(Boolean value) { req.setHideSigners(value); return this; }

        /**
         * Sets {@code hide_signer_count}. Not available with a digital certificate signer.
         * @param value whether signers are also not told how many they are, or null to omit; true requires hidden signers
         * @return this builder
         */
        public Builder hideSignerCount(Boolean value) { req.setHideSignerCount(value); return this; }

        /**
         * Requires a signature image for virtual signing, except with a digital certificate.
         * @param value true to require an image, false for normal signing, or null to omit
         * @return this builder
         */
        public Builder requireSignatureImage(Boolean value) { req.setRequireSignatureImage(value); return this; }

        /**
         * Sets {@code approvers}.
         * @param value distinct reviewers who must all approve before signing on a paid plan, or null to omit
         * @return this builder
         */
        public Builder approvers(List<ApproverReference> value) { req.setApprovers(value); return this; }

        /**
         * Sets {@code allow_handoff}.
         * @param value whether eligible signers can transfer once on a paid plan, or null to omit
         * @return this builder
         */
        public Builder allowHandoff(Boolean value) { req.setAllowHandoff(value); return this; }

        /** Creates an empty builder. */
        public Builder() {}

        /**
         * Sets the method for the object being built.
         *
         * @param method the method
         * @return this builder
         */
        public Builder method(String method) { req.setMethod(method); return this; }

        /**
         * Sets the signers. Direct collect creation may omit this list to infer all signers
         * from fields. Estimates and scheduled sends require explicit signers.
         *
         * @param signers the signers
         * @return this builder
         */
        public Builder signers(List<SignerReference> signers) { req.setSigners(signers); return this; }

        /**
         * Sets the message for the object being built.
         *
         * @param message the message
         * @return this builder
         */
        public Builder message(String message) { req.setMessage(message); return this; }

        /**
         * Sets the expiration timestamp for the object being built.
         *
         * @param expiresAt ISO-8601 date or date-time at least one hour ahead
         * @return this builder
         */
        public Builder expiresAt(String expiresAt) { req.setExpiresAt(expiresAt); return this; }

        /**
         * Sets the copy recipients (workspace signer IDs) for the object being built.
         *
         * @param copyReceivers the copy recipients (workspace signer IDs)
         * @return this builder
         */
        public Builder copyReceivers(List<String> copyReceivers) { req.setCopyReceivers(copyReceivers); return this; }

        /**
         * Sets collect placements. Every page needs page_id and fields. Each field needs
         * signer_id, field_id and display_settings with left, top, width, height and fontSize.
         * Optional field_name (text up to 255 characters without HTML) and field_required
         * (boolean) change the field on this document only; null keeps its definition.
         * Signature, initial and signatureDate fields ignore both.
         *
         * @param entries the entries
         * @return this builder
         */
        public Builder entries(List<Object> entries) { req.setEntries(entries); return this; }

        /**
         * Sets the automatic e-mail reminder cadence.
         *
         * @param reminder {@code daily}, {@code weekly}, or {@code null} to disable reminders
         * @return this builder
         */
        public Builder reminder(String reminder) { req.setReminder(reminder); return this; }

        /**
         * Sets whether each signer must scroll to the end before signing (null omits the option).
         * @param value whether each signer must scroll to the end before signing (null omits the option)
         * @return this builder
         */
        public Builder requireScrollToEnd(Boolean value) { req.setRequireScrollToEnd(value); return this; }

        /**
         * Builds the configured assignment-creation request.
         *
         * @return the configured assignment-creation request
         */
        public CreateAssignmentRequest build() { return req; }
    }
    @JsonProperty("max_total_credits")
    private BigDecimal maxTotalCredits;

    /** Nonnegative credit ceiling; the API refuses higher cost with 409 CreditCeilingExceeded. Estimates ignore this field.
     * @return the max_total_credits value, or null when absent
     */
    public BigDecimal getMaxTotalCredits() { return maxTotalCredits; }

    /** Sets max_total_credits.
     * @param value the max_total_credits value
     */
    public void setMaxTotalCredits(BigDecimal value) { maxTotalCredits = value; }

}
