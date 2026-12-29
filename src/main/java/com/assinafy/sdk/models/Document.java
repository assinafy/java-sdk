package com.assinafy.sdk.models;

import com.assinafy.sdk.util.ResponseHandler;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * A document resource. The API returns this one shape from upload, list, search, get, rename, and
 * create-from-template, so a field that a given response does not populate is {@code null} rather
 * than a different Java type. Newly uploaded documents, for example, carry no {@code assignment}
 * and no {@code pages} until processing reaches {@code metadata_ready}.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class Document {

    @JsonProperty("awaiting_certification")
    private Boolean awaitingCertification;

    @JsonProperty("require_scroll_to_end")
    private Boolean requireScrollToEnd;

    /** {@return the scroll requirement on an expanded open signer view, or null if absent} */
    public Boolean getRequireScrollToEnd() { return requireScrollToEnd; }

    /**
     * Sets the scroll requirement on an expanded open signer view, or null if absent.
     * @param value the scroll requirement on an expanded open signer view, or null if absent
     */
    public void setRequireScrollToEnd(Boolean value) { requireScrollToEnd = value; }

    @JsonProperty("page_count")
    private Integer pageCount;

    /** {@return the number of pages in a public document read, otherwise null} */
    public Integer getPageCount() { return pageCount; }

    /**
     * Sets {@code page_count}.
     * @param value the number of pages in a public document read, otherwise null
     */
    public void setPageCount(Integer value) { pageCount = value; }

    @JsonProperty("created_by")
    private String createdBy;

    /** {@return the sender or workspace name in a public document read, otherwise null} */
    public String getCreatedBy() { return createdBy; }

    /**
     * Sets {@code created_by}.
     * @param value the sender or workspace name in a public document read, otherwise null
     */
    public void setCreatedBy(String value) { createdBy = value; }

    @JsonProperty("team_id")
    private String teamId;

    /** {@return the team ID, or null for workspace-wide visibility} */
    public String getTeamId() { return teamId; }

    /**
     * Sets the team that holds the document or envelope.
     * @param teamId team ID, or null for no team
     */
    public void setTeamId(String teamId) { this.teamId = teamId; }

    @JsonProperty("resource")
    private String resource;

    @JsonProperty("id")
    private String id;

    @JsonProperty("account_id")
    private String accountId;

    @JsonProperty("template_id")
    private String templateId;

    @JsonProperty("name")
    private String name;

    @JsonProperty("status")
    private String status;

    @JsonProperty("assignment")
    private Assignment assignment;

    // Deprecated top-level download links; use artifacts for link discovery.
    @JsonProperty("download_url")
    private String downloadUrl;

    @JsonProperty("download_final_url")
    private String downloadFinalUrl;

    @JsonProperty("signing_url")
    private String signingUrl;

    @JsonProperty("artifacts")
    private DocumentArtifacts artifacts;

    @JsonProperty("pages")
    private List<DocumentPage> pages;

    @JsonProperty("tags")
    private List<Tag> tags;

    @JsonProperty("created_at")
    private String createdAt;

    @JsonProperty("updated_at")
    private String updatedAt;

    @JsonProperty("is_readable")
    private Boolean isReadable;

    @JsonProperty("is_closed")
    private Boolean isClosed;

    @JsonProperty("has_contract")
    private Boolean hasContract;

    @JsonProperty("verification_code")
    private String verificationCode;

    @JsonProperty("verification_url")
    private String verificationUrl;

    @JsonProperty("decline_reason")
    private String declineReason;

    /** Legacy raw view of the signer who declined the document. */
    @JsonProperty("declined_by")
    private Object declinedBy;

    @JsonProperty("activities")
    private List<DocumentActivity> activities;

    /**
     * Creates an empty document.
     */
    public Document() {}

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
     * Returns the account ID.
     *
     * @return the account ID
     */
    public String getAccountId() { return accountId; }

    /**
     * Sets the account ID.
     *
     * @param accountId the account ID
     */
    public void setAccountId(String accountId) { this.accountId = accountId; }

    /**
     * Returns the template ID.
     *
     * @return the template ID
     */
    public String getTemplateId() { return templateId; }

    /**
     * Sets the template ID.
     *
     * @param templateId the template ID
     */
    public void setTemplateId(String templateId) { this.templateId = templateId; }

    /**
     * Returns the name.
     *
     * @return the name
     */
    public String getName() { return name; }

    /**
     * Sets the name.
     *
     * @param name the name
     */
    public void setName(String name) { this.name = name; }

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
     * Returns the assignment.
     *
     * @return the assignment
     */
    public Assignment getAssignment() { return assignment; }

    /**
     * Sets the assignment.
     *
     * @param assignment the assignment
     */
    public void setAssignment(Assignment assignment) { this.assignment = assignment; }

    /**
     * @deprecated Use {@link #getArtifacts()} for {@code original}, {@code thumbnail},
     * {@code certificated}, and other download links.
     *
     * @return the download URL
     */
    @Deprecated
    public String getDownloadUrl() { return downloadUrl; }

    /**
     * Sets the download URL.
     *
     * @param downloadUrl the download URL
     */
    public void setDownloadUrl(String downloadUrl) { this.downloadUrl = downloadUrl; }

    /**
     * @deprecated Use {@link #getArtifacts()} for download links.
     *
     * @return the final-download URL
     */
    @Deprecated
    public String getDownloadFinalUrl() { return downloadFinalUrl; }

    /**
     * Sets the final-download URL.
     *
     * @param downloadFinalUrl the final-download URL
     */
    public void setDownloadFinalUrl(String downloadFinalUrl) { this.downloadFinalUrl = downloadFinalUrl; }

    /**
     * Returns the signing URL.
     *
     * @return the signing URL
     */
    public String getSigningUrl() { return signingUrl; }

    /**
     * Sets the signing URL.
     *
     * @param signingUrl the signing URL
     */
    public void setSigningUrl(String signingUrl) { this.signingUrl = signingUrl; }

    /**
     * Returns the artifacts.
     *
     * @return the artifacts
     */
    public DocumentArtifacts getArtifacts() { return artifacts; }

    /**
     * Sets the artifacts.
     *
     * @param artifacts the artifacts
     */
    public void setArtifacts(DocumentArtifacts artifacts) { this.artifacts = artifacts; }

    /**
     * Returns the pages.
     *
     * @return the pages
     */
    public List<DocumentPage> getPages() { return pages; }

    /**
     * Sets the pages.
     *
     * @param pages the pages
     */
    public void setPages(List<DocumentPage> pages) { this.pages = pages; }

    /**
     * Returns the tags.
     *
     * @return the tags
     */
    public List<Tag> getTags() { return tags; }

    /**
     * Sets the tags.
     *
     * @param tags the tags
     */
    public void setTags(List<Tag> tags) { this.tags = tags; }

    /**
     * Returns the creation timestamp.
     *
     * @return the creation timestamp
     */
    public String getCreatedAt() { return createdAt; }

    /**
     * Sets the creation timestamp.
     *
     * @param createdAt the creation timestamp
     */
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    /**
     * Returns the last-update timestamp.
     *
     * @return the last-update timestamp
     */
    public String getUpdatedAt() { return updatedAt; }

    /**
     * Sets the last-update timestamp.
     *
     * @param updatedAt the last-update timestamp
     */
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }

    /**
     * Returns the closed flag.
     *
     * @return the closed flag
     */
    public Boolean getIsClosed() { return isClosed; }

    /**
     * Sets the closed flag.
     *
     * @param isClosed the closed flag
     */
    public void setIsClosed(Boolean isClosed) { this.isClosed = isClosed; }

    /**
     * Returns whether the document has tracked contract terms or an amendment link.
     *
     * @return the contract-tracking flag, or {@code null} when omitted
     */
    public Boolean getHasContract() { return hasContract; }

    /**
     * Sets the contract-tracking flag.
     *
     * @param hasContract whether contract data exists
     */
    public void setHasContract(Boolean hasContract) { this.hasContract = hasContract; }

    /**
     * Returns the public code printed on the certificate page.
     *
     * @return the verification code, or {@code null}
     */
    public String getVerificationCode() { return verificationCode; }

    /**
     * Sets the response-specific verification code.
     *
     * @param verificationCode public verification code
     */
    public void setVerificationCode(String verificationCode) { this.verificationCode = verificationCode; }

    /**
     * Returns the public document-verification page URL.
     *
     * @return the verification URL, or {@code null}
     */
    public String getVerificationUrl() { return verificationUrl; }

    /**
     * Sets the response-specific verification URL.
     *
     * @param verificationUrl public verification URL
     */
    public void setVerificationUrl(String verificationUrl) { this.verificationUrl = verificationUrl; }

    /**
     * Returns the decline reason.
     *
     * @return the decline reason
     */
    public String getDeclineReason() { return declineReason; }

    /**
     * Sets the decline reason.
     *
     * @param declineReason the decline reason
     */
    public void setDeclineReason(String declineReason) { this.declineReason = declineReason; }

    /**
     * Returns the declining signer.
     *
     * @return the declining signer
     */
    public Object getDeclinedBy() { return declinedBy; }

    /**
     * Sets the declining signer.
     *
     * @param declinedBy the declining signer
     */
    public void setDeclinedBy(Object declinedBy) { this.declinedBy = declinedBy; }

    /**
     * Typed view of the documented {@code declined_by} signer.
     *
     * @return the declining signer
     */
    @JsonIgnore
    public Signer getDeclinedBySigner() {
        if (declinedBy == null) return null;
        return declinedBy instanceof Signer signer
                ? signer
                : ResponseHandler.convert(declinedBy, Signer.class);
    }

    /**
     * @deprecated Not returned by the API; always {@code null}.
     *
     * @return the activities
     */
    @Deprecated
    public List<DocumentActivity> getActivities() { return activities; }

    /**
     * @deprecated Not returned by the API; always {@code null}.
     *
     * @param activities the activities
     */
    @Deprecated
    public void setActivities(List<DocumentActivity> activities) { this.activities = activities; }

    @JsonProperty("envelope_id")
    private String envelopeId;

    /** Only on <code>GET /v1/documents/{documentId}?expand=envelope_id</code> read by the workspace, not in document lists or webhooks, so their payloads keep their shape: the envelope this document is in, or <code>null</code> for a document sent on its own, taken out of its envelope, or whose envelope was deleted.
     * @return the envelope_id value, or null when absent
     */
    public String getEnvelopeId() { return envelopeId; }

    /** Sets envelope_id.
     * @param value the envelope_id value
     */
    public void setEnvelopeId(String value) { envelopeId = value; }

    @JsonProperty("envelope")
    private DocumentEnvelope envelope;

    /** Envelope ID and name when explicitly expanded.
     * @return the envelope value, or null when absent
     */
    public DocumentEnvelope getEnvelope() { return envelope; }

    /** Sets envelope.
     * @param value the envelope value
     */
    public void setEnvelope(DocumentEnvelope value) { envelope = value; }

    @JsonProperty("position")
    private Integer position;

    /** One-based position in an envelope response.
     * @return the position value, or null when absent
     */
    public Integer getPosition() { return position; }

    /** Sets position.
     * @param value the position value
     */
    public void setPosition(Integer value) { position = value; }

    @JsonProperty("signers")
    private List<Signer> signers;

    /** Signers returned in an envelope document.
     * @return the signers value, or null when absent
     */
    public List<Signer> getSigners() { return signers; }

    /** Sets signers.
     * @param value the signers value
     */
    public void setSigners(List<Signer> value) { signers = value; }

    @JsonProperty("current_signer")
    private Signer currentSigner;

    /** Current signer from the signer-facing document response.
     * @return the current_signer value, or null when absent
     */
    public Signer getCurrentSigner() { return currentSigner; }

    /** Sets current_signer.
     * @param value the current_signer value
     */
    public void setCurrentSigner(Signer value) { currentSigner = value; }

    @JsonProperty("is_signer_access_closed")
    private Boolean isSignerAccessClosed;

    /** Whether signer access has closed.
     * @return the is_signer_access_closed value, or null when absent
     */
    public Boolean getIsSignerAccessClosed() { return isSignerAccessClosed; }

    /** Sets is_signer_access_closed.
     * @param value the is_signer_access_closed value
     */
    public void setIsSignerAccessClosed(Boolean value) { isSignerAccessClosed = value; }

    @JsonProperty("certified_copy")
    private CertifiedCopy certifiedCopy;

    /** Whether the signer can request the certified copy again.
     * @return the certified_copy value, or null when absent
     */
    public CertifiedCopy getCertifiedCopy() { return certifiedCopy; }

    /** Sets certified_copy.
     * @param value the certified_copy value
     */
    public void setCertifiedCopy(CertifiedCopy value) { certifiedCopy = value; }

    /** {@return whether everyone has signed and certification is queued, or null outside expanded search} */
    public Boolean getAwaitingCertification() { return awaitingCertification; }

    /**
     * Sets the expanded search flag.
     * @param value whether everyone has signed and certification is queued, or null outside expanded search
     */
    public void setAwaitingCertification(Boolean value) { awaitingCertification = value; }

    /**
     * Whether the signer code satisfies the document's certificate or identity check for reading.
     * An identity review in progress permits reading without implying approval.
     * @return the access flag, or null outside a signer-code document list
     */
    public Boolean getIsReadable() { return isReadable; }

    /**
     * Sets the signer read permission.
     * @param value the signer-code read flag, or null when omitted
     */
    public void setIsReadable(Boolean value) { isReadable = value; }
}
