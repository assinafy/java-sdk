package com.assinafy.sdk.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Represents the signer in an Assinafy API response.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class Signer {

    @JsonProperty("role")
    private String role;

    /** {@return the current participant's role, such as approver, or null if omitted} */
    public String getRole() { return role; }

    /** Sets the current participant's role.
     * @param value role or null
     */
    public void setRole(String value) { role = value; }

    @JsonProperty("allow_handoff")
    private Boolean allowHandoff;

    /** {@return the sender's handoff setting, or null if absent. Check the workflow for eligibility} */
    public Boolean getAllowHandoff() { return allowHandoff; }

    /** Sets the sender's permission to transfer.
     * @param value permission or null
     */
    public void setAllowHandoff(Boolean value) { allowHandoff = value; }

    @JsonProperty("language")
    private String language;

    /** {@return preferred language (pt-BR or en), or null before a choice} */
    public String getLanguage() { return language; }

    /**
     * Sets the preference returned by the API.
     * @param language preferred language or null
     */
    public void setLanguage(String language) { this.language = language; }

    @JsonProperty("resource")
    private String resource;

    @JsonProperty("id")
    private String id;

    @JsonProperty("full_name")
    private String fullName;

    @JsonProperty("email")
    private String email;

    @JsonProperty("whatsapp_phone_number")
    private String whatsappPhoneNumber;

    @JsonProperty("cpf")
    private String cpf;

    @JsonProperty("government_id")
    private String governmentId;

    @JsonProperty("has_accepted_terms")
    private Boolean hasAcceptedTerms;

    @JsonProperty("has_signature")
    private Boolean hasSignature;

    @JsonProperty("has_initial")
    private Boolean hasInitial;

    /**
     * Whether the signer opted to reuse their signature across processes. Returned by the
     * signer self-service {@code GET /signers/self} endpoint; set via the {@code reuse}
     * parameter on {@code uploadSignature}.
     */
    @JsonProperty("is_signature_reusable")
    private Boolean isSignatureReusable;

    @JsonProperty("verification_method")
    private String verificationMethod;

    /** Returns the current request's verification method, populated by signer self-service.
     * @return the current request's verification method, populated by signer self-service
     */
    public String getVerificationMethod() { return verificationMethod; }

    /** Sets the verificationMethod.
     * @param verificationMethod the current request's verification method
     */
    public void setVerificationMethod(String verificationMethod) { this.verificationMethod = verificationMethod; }

    /**
     * Creates an empty signer.
     */
    public Signer() {}

    /**
     * Returns the resource type.
     *
     * @return the resource type
     */
    public String getResource() { return resource; }

    /**
     * Sets the resource type.
     *
     * @param resource the resource type
     */
    public void setResource(String resource) { this.resource = resource; }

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
     * @param email the email address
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
     * @param whatsappPhoneNumber the WhatsApp phone number
     */
    public void setWhatsappPhoneNumber(String whatsappPhoneNumber) { this.whatsappPhoneNumber = whatsappPhoneNumber; }

    /**
     * Returns the signer's normalized CPF (11 digits) or CNPJ (14 characters, possibly
     * alphanumeric).
     *
     * @return the CPF/CNPJ, or {@code null} when none is recorded
     */
    public String getGovernmentId() { return governmentId; }

    /**
     * Sets the signer's CPF/CNPJ.
     *
     * @param governmentId the CPF/CNPJ
     */
    public void setGovernmentId(String governmentId) { this.governmentId = governmentId; }

    /**
     * @deprecated Signer responses carry the CPF/CNPJ as {@code government_id}; use
     * {@link #getGovernmentId()}.
     * @return a retained CPF/CNPJ response value, or {@code null}
     */
    @Deprecated
    public String getCpf() { return cpf; }

    /**
     * @deprecated Retained for decoding older response payloads.
     * @param cpf the retained CPF/CNPJ value
     */
    @Deprecated
    public void setCpf(String cpf) { this.cpf = cpf; }

    /**
     * Returns the terms-acceptance flag.
     *
     * @return the terms-acceptance flag
     */
    public Boolean getHasAcceptedTerms() { return hasAcceptedTerms; }

    /**
     * Sets the terms-acceptance flag.
     *
     * @param hasAcceptedTerms the terms-acceptance flag
     */
    public void setHasAcceptedTerms(Boolean hasAcceptedTerms) { this.hasAcceptedTerms = hasAcceptedTerms; }

    /**
     * Returns the signature-presence flag.
     *
     * @return the signature-presence flag
     */
    public Boolean getHasSignature() { return hasSignature; }

    /**
     * Sets the signature-presence flag.
     *
     * @param hasSignature the signature-presence flag
     */
    public void setHasSignature(Boolean hasSignature) { this.hasSignature = hasSignature; }

    /**
     * Returns the initial-presence flag.
     *
     * @return the initial-presence flag
     */
    public Boolean getHasInitial() { return hasInitial; }

    /**
     * Sets the initial-presence flag.
     *
     * @param hasInitial the initial-presence flag
     */
    public void setHasInitial(Boolean hasInitial) { this.hasInitial = hasInitial; }

    /**
     * Returns the signature-reuse flag.
     *
     * @return the signature-reuse flag
     */
    public Boolean getIsSignatureReusable() { return isSignatureReusable; }

    /**
     * Sets the signature-reuse flag.
     *
     * @param isSignatureReusable the signature-reuse flag
     */
    public void setIsSignatureReusable(Boolean isSignatureReusable) { this.isSignatureReusable = isSignatureReusable; }
    @JsonProperty("notification_methods")
    private List<String> notificationMethods;

    /** Notification channels on the current signature request.
     * @return the notification_methods value, or null when absent
     */
    public List<String> getNotificationMethods() { return notificationMethods; }

    /** Sets notification_methods.
     * @param value the notification_methods value
     */
    public void setNotificationMethods(List<String> value) { notificationMethods = value; }

    @JsonProperty("completed")
    private Boolean completed;

    /** Whether this signer has signed the document.
     * @return the completed value, or null when absent
     */
    public Boolean getCompleted() { return completed; }

    /** Sets completed.
     * @param value the completed value
     */
    public void setCompleted(Boolean value) { completed = value; }

    @JsonProperty("signed_at")
    private String signedAt;

    /** ISO 8601 signing timestamp, or null until signed.
     * @return the signed_at value, or null when absent
     */
    public String getSignedAt() { return signedAt; }

    /** Sets signed_at.
     * @param value the signed_at value
     */
    public void setSignedAt(String value) { signedAt = value; }

}
