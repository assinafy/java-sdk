package com.assinafy.sdk.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Signer selection for assignment or template-document requests.
 *
 * <p>{@code verification_method} accepts {@code Email}, {@code Whatsapp},
 * {@code DigitalCertificate}, {@code IdDocumentFaceMatchBasic} or {@code Bypass} (signing without a
 * verification code; needs the workspace's {@code VerificationBypass} signing feature). A nonempty
 * {@code notification_methods} array contains one channel matching Email/WhatsApp verification;
 * DigitalCertificate, IdDocumentFaceMatchBasic and Bypass permit either, and a Bypass signer may
 * also name {@code Bypass} (no invitation). Null lets the API infer delivery
 * defaults. The SDK forwards an empty array unchanged. The API can infer a channel from it. Signing steps are all-or-none and
 * contiguous from 1. Supply either an existing signer {@code id}, or an {@code email} so the API
 * can reuse or create the contact; {@code name} and an E.164 WhatsApp number are optional creation
 * fields. {@code DigitalCertificate} is valid
 * for virtual templates without placed signer fields; the API rejects it for collect templates.
 *
 * @see com.assinafy.sdk.resources.AssignmentResource#create(String, CreateAssignmentRequest)
 * @see com.assinafy.sdk.resources.DocumentResource#createFromTemplate(String, CreateDocumentFromTemplateRequest, String)
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TemplateSigner {

    @JsonProperty("sign_as")
    private String signAs;

    /** {@return the signing capacity for this role, or null for Sign} */
    public String getSignAs() { return signAs; }

    /**
     * Sets the signing capacity for this role, or null for Sign.
     * @param value the signing capacity for this role, or null for Sign
     */
    public void setSignAs(String value) { signAs = value; }

    @JsonProperty("role_id")
    private String roleId;

    @JsonProperty("id")
    private String id;

    @JsonProperty("name")
    private String name;

    @JsonProperty("email")
    private String email;

    @JsonProperty("whatsapp_phone_number")
    private String whatsappPhoneNumber;

    @JsonProperty("verification_method")
    private String verificationMethod;

    @JsonProperty("notification_methods")
    private List<String> notificationMethods;

    /** Optional positive integer controlling signing order (see {@link SignerReference#getStep()}). */
    @JsonProperty("step")
    private Integer step;

    /**
     * Creates an empty template signer.
     */
    public TemplateSigner() {}

    /**
     * Creates a builder for a template signer.
     *
     * @return a new builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Returns the role ID.
     *
     * @return the role ID
     */
    public String getRoleId() { return roleId; }

    /**
     * Sets the role ID.
     *
     * @param roleId the role ID
     */
    public void setRoleId(String roleId) { this.roleId = roleId; }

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
     * Returns the full name used when an email contact must be created.
     *
     * @return the full name, or {@code null}
     */
    public String getName() { return name; }

    /**
     * Sets the full name used when an email contact must be created.
     *
     * @param name the full name
     */
    public void setName(String name) { this.name = name; }

    /**
     * Returns the email used to reuse or create a signer when no ID is supplied.
     *
     * @return the signer email, or {@code null}
     */
    public String getEmail() { return email; }

    /**
     * Sets the email used to reuse or create a signer when no ID is supplied.
     *
     * @param email the signer email
     */
    public void setEmail(String email) { this.email = email; }

    /**
     * Returns the WhatsApp number used only when a new email contact is created.
     *
     * @return the WhatsApp number, or {@code null}
     */
    public String getWhatsappPhoneNumber() { return whatsappPhoneNumber; }

    /**
     * Sets the WhatsApp number used only when a new email contact is created.
     *
     * @param whatsappPhoneNumber the WhatsApp number in E.164 form
     */
    public void setWhatsappPhoneNumber(String whatsappPhoneNumber) {
        this.whatsappPhoneNumber = whatsappPhoneNumber;
    }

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
     * Builder for {@link TemplateSigner}.
     */
    public static final class Builder {
        /** Sets embedded.
         * @param value the embedded value
         * @return this builder
         */
        public Builder embedded(Boolean value) { ts.setEmbedded(value); return this; }

        private final TemplateSigner ts = new TemplateSigner();

        /** Creates an empty builder. */
        public Builder() {}

        /**
         * Sets the role ID for the object being built.
         *
         * @param roleId the role ID
         * @return this builder
         */
        public Builder roleId(String roleId) { ts.setRoleId(roleId); return this; }

        /**
         * Sets the ID for the object being built.
         *
         * @param id the ID
         * @return this builder
         */
        public Builder id(String id) { ts.setId(id); return this; }

        /**
         * Sets the full name for an inline signer contact.
         *
         * @param name the full name
         * @return this builder
         */
        public Builder name(String name) { ts.setName(name); return this; }

        /**
         * Sets the email for an inline signer contact.
         *
         * @param email the email address
         * @return this builder
         */
        public Builder email(String email) { ts.setEmail(email); return this; }

        /**
         * Sets the WhatsApp number for an inline signer contact.
         *
         * @param phone the WhatsApp number in E.164 form
         * @return this builder
         */
        public Builder whatsappPhoneNumber(String phone) { ts.setWhatsappPhoneNumber(phone); return this; }

        /**
         * Sets the verification method for the object being built.
         *
         * @param method the verification method
         * @return this builder
         */
        public Builder verificationMethod(String method) { ts.setVerificationMethod(method); return this; }

        /**
         * Sets the notification methods for the object being built.
         *
         * @param methods the notification methods
         * @return this builder
         */
        public Builder notificationMethods(List<String> methods) { ts.setNotificationMethods(methods); return this; }

        /**
         * Sets the step for the object being built.
         *
         * @param step the step
         * @return this builder
         */
        public Builder step(Integer step) { ts.setStep(step); return this; }

        /**
         * Sets the signing capacity for this role, or null for Sign.
         * @param value the signing capacity for this role, or null for Sign
         * @return this builder
         */
        public Builder signAs(String value) { ts.setSignAs(value); return this; }

        /**
         * Builds the configured template signer.
         *
         * @return the configured template signer
         */
        public TemplateSigner build() { return ts; }
    }
    @JsonProperty("embedded")
    private Boolean embedded;

    /** Sign inside the registered application iframe; requires Email or Whatsapp verification and the Embed feature.
     * @return the embedded value, or null when absent
     */
    public Boolean getEmbedded() { return embedded; }

    /** Sets embedded.
     * @param value the embedded value
     */
    public void setEmbedded(Boolean value) { embedded = value; }

}
