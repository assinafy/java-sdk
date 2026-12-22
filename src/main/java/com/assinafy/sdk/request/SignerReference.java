package com.assinafy.sdk.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Signer selection for assignment or envelope requests.
 *
 * <p>{@code verification_method} accepts {@code Email}, {@code Whatsapp},
 * {@code DigitalCertificate}, {@code IdDocumentFaceMatchBasic} or {@code Bypass} (signing without a
 * verification code; needs the workspace's {@code VerificationBypass} signing feature). A nonempty
 * {@code notification_methods} array contains one channel matching Email/WhatsApp verification;
 * DigitalCertificate, IdDocumentFaceMatchBasic and Bypass permit either, and a Bypass signer may
 * also name {@code Bypass} (no invitation). Null lets the API infer delivery
 * defaults. The SDK forwards an empty array unchanged. The API can infer a channel from it. Signing steps are all-or-none and
 * contiguous from 1. A digital-certificate signer requires {@code method: virtual} and is alone
 * in its step. Envelope signers have one capacity across all their documents and no steps.
 *
 * @see com.assinafy.sdk.resources.AssignmentResource#create(String, CreateAssignmentRequest)
 * @see com.assinafy.sdk.resources.EnvelopeResource#create(CreateEnvelopeRequest)
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SignerReference {

    @JsonProperty("id")
    private String id;

    @JsonProperty("verification_method")
    private String verificationMethod;

    @JsonProperty("notification_methods")
    private List<String> notificationMethods;

    /**
     * Positive integer controlling signing order. Signers sharing the same step sign in
     * parallel; a step activates only after every signer in the previous step has signed.
     * When supplied for one signer it must be supplied for all.
     */
    @JsonProperty("step")
    private Integer step;

    /**
     * Creates an empty signer reference.
     */
    public SignerReference() {}

    /**
     * Creates a signer reference for an existing signer ID.
     *
     * @param id existing signer ID
     * @return a signer reference for the supplied ID
     */
    public static SignerReference ofId(String id) {
        SignerReference ref = new SignerReference();
        ref.setId(id);
        return ref;
    }

    /**
     * Creates a builder for a signer reference.
     *
     * @return a new builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Returns the ID.
     *
     * @return the ID
     */
    public String getId() { return id; }

    /**
     * Sets the ID.
     *
     * @param id the ID
     */
    public void setId(String id) { this.id = id; }

    /**
     * Returns the verification method.
     *
     * @return the verification method
     */
    public String getVerificationMethod() { return verificationMethod; }

    /**
     * Sets the verification method.
     *
     * @param verificationMethod the verification method
     */
    public void setVerificationMethod(String verificationMethod) { this.verificationMethod = verificationMethod; }

    /**
     * Returns the notification methods.
     *
     * @return the notification methods
     */
    public List<String> getNotificationMethods() { return notificationMethods; }

    /**
     * Sets the notification methods.
     *
     * @param notificationMethods the notification methods
     */
    public void setNotificationMethods(List<String> notificationMethods) { this.notificationMethods = notificationMethods; }

    /**
     * Returns the step.
     *
     * @return the step
     */
    public Integer getStep() { return step; }

    /**
     * Sets the step.
     *
     * @param step the step
     */
    public void setStep(Integer step) { this.step = step; }

    /**
     * Builder for {@link SignerReference}.
     */
    public static final class Builder {
        /** Sets embedded.
         * @param value the embedded value
         * @return this builder
         */
        public Builder embedded(Boolean value) { ref.setEmbedded(value); return this; }

        /** Sets the assignment capacity (for example Witness).
         * @param value capacity or null for Sign
         * @return this builder
         */
        public Builder signAs(String value) { ref.setSignAs(value); return this; }

        private final SignerReference ref = new SignerReference();

        /** Creates an empty builder. */
        public Builder() {}

        /**
         * Sets the ID for the object being built.
         *
         * @param id the ID
         * @return this builder
         */
        public Builder id(String id) { ref.setId(id); return this; }

        /**
         * Sets the verification method for the object being built.
         *
         * @param method the verification method
         * @return this builder
         */
        public Builder verificationMethod(String method) { ref.setVerificationMethod(method); return this; }

        /**
         * Sets the notification methods for the object being built.
         *
         * @param methods the notification methods
         * @return this builder
         */
        public Builder notificationMethods(List<String> methods) { ref.setNotificationMethods(methods); return this; }

        /**
         * Sets the step for the object being built.
         *
         * @param step the step
         * @return this builder
         */
        public Builder step(Integer step) { ref.setStep(step); return this; }

        /**
         * Builds the configured signer reference.
         *
         * @return the configured signer reference
         */
        public SignerReference build() { return ref; }
    }
    @JsonProperty("embedded")
    private Boolean embedded;

    /** Sign inside the registered application iframe; requires Email, Whatsapp or Bypass verification and the Embed feature.
     * @return the embedded value, or null when absent
     */
    public Boolean getEmbedded() { return embedded; }

    /** Sets embedded.
     * @param value the embedded value
     */
    public void setEmbedded(Boolean value) { embedded = value; }

    @JsonProperty("sign_as")
    private String signAs;

    /** Assignment signing capacity printed on the certificate; null means Sign.
     * @return the sign_as value, or null when absent
     */
    public String getSignAs() { return signAs; }

    /** Sets sign_as.
     * @param value the sign_as value
     */
    public void setSignAs(String value) { signAs = value; }
}
