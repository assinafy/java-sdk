package com.assinafy.sdk.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** Result of looking up a signed document by its public signature hash. */
@JsonIgnoreProperties(ignoreUnknown = true)
public class DocumentVerification {

    @JsonProperty("erased_at")
    private String erasedAt;

    @JsonProperty("hash")
    private String hash;

    @JsonProperty("id")
    private String id;

    @JsonProperty("agreement_code")
    private String agreementCode;

    @JsonProperty("status")
    private String status;

    @JsonProperty("page_count")
    private String pageCount;

    @JsonProperty("signer_count")
    private String signerCount;

    @JsonProperty("completed_count")
    private Integer completedCount;

    @JsonProperty("completed_at")
    private String completedAt;

    @JsonProperty("verified_at")
    private String verifiedAt;

    @JsonProperty("is_valid")
    private Boolean isValid;

    @JsonProperty("message")
    private String message;

    /**
     * Creates an empty document verification.
     */
    public DocumentVerification() {}

    /**
     * Returns the hash.
     *
     * @return the hash
     */
    public String getHash() { return hash; }

    /**
     * Sets the hash.
     *
     * @param hash the hash
     */
    public void setHash(String hash) { this.hash = hash; }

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
     * Returns the agreement code printed on the document certificate.
     *
     * @return the agreement code, or {@code null} when the API returns none
     */
    public String getAgreementCode() { return agreementCode; }

    /**
     * Sets the agreement code.
     *
     * @param agreementCode the agreement code printed on the document certificate
     */
    public void setAgreementCode(String agreementCode) { this.agreementCode = agreementCode; }

    /**
     * Returns the status.
     *
     * @return the status
     */
    public String getStatus() { return status; }

    /**
     * Sets the status.
     *
     * @param status the status
     */
    public void setStatus(String status) { this.status = status; }

    /**
     * Returns the page count.
     *
     * @return the page count
     */
    public String getPageCount() { return pageCount; }

    /**
     * Sets the page count.
     *
     * @param pageCount the page count
     */
    public void setPageCount(String pageCount) { this.pageCount = pageCount; }

    /**
     * Returns the signer count, null when the document hides how many signers it has.
     *
     * @return the signer count
     */
    public String getSignerCount() { return signerCount; }

    /**
     * Sets the signer count.
     *
     * @param signerCount the signer count
     */
    public void setSignerCount(String signerCount) { this.signerCount = signerCount; }

    /**
     * Returns the completed signer count, null when the document hides how many signers it has.
     *
     * @return the completed signer count
     */
    public Integer getCompletedCount() { return completedCount; }

    /**
     * Sets the completed signer count.
     *
     * @param completedCount the completed signer count
     */
    public void setCompletedCount(Integer completedCount) { this.completedCount = completedCount; }

    /**
     * Returns the completion timestamp.
     *
     * @return the completion timestamp
     */
    public String getCompletedAt() { return completedAt; }

    /**
     * Sets the completion timestamp.
     *
     * @param completedAt the completion timestamp
     */
    public void setCompletedAt(String completedAt) { this.completedAt = completedAt; }

    /**
     * Returns the verification timestamp.
     *
     * @return the verification timestamp
     */
    public String getVerifiedAt() { return verifiedAt; }

    /**
     * Sets the verification timestamp.
     *
     * @param verifiedAt the verification timestamp
     */
    public void setVerifiedAt(String verifiedAt) { this.verifiedAt = verifiedAt; }

    /**
     * Returns the validity flag.
     *
     * @return the validity flag
     */
    public Boolean getIsValid() { return isValid; }

    /**
     * Sets the validity flag.
     *
     * @param isValid the validity flag
     */
    public void setIsValid(Boolean isValid) { this.isValid = isValid; }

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
    @JsonProperty("certificated_at")
    private String certificatedAt;

    /** When certification was first recorded by the document_ready event. Null when no certification event is available, including some historical documents.
     * @return the certificated_at value, or null when absent
     */
    public String getCertificatedAt() { return certificatedAt; }

    /** Sets certificated_at.
     * @param value the certificated_at value
     */
    public void setCertificatedAt(String value) { certificatedAt = value; }

    /** {@return retention erasure timestamp, or null while the original remains} */
    public String getErasedAt() { return erasedAt; }

    /**
     * Sets the retention erasure time.
     * @param value retention erasure timestamp, or null while the original remains
     */
    public void setErasedAt(String value) { erasedAt = value; }
}
