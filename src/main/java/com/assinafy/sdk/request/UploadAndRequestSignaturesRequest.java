package com.assinafy.sdk.request;

import java.util.List;
import java.util.Map;

/**
 * Request payload for uploading a document and requesting signatures.
 */
public class UploadAndRequestSignaturesRequest {
    private Boolean hideSigners;

    /** {@return whether signers are hidden from each other on a paid plan, or null to omit} */
    public Boolean getHideSigners() { return hideSigners; }

    /**
     * Sets {@code hide_signers}. Not available with a digital certificate signer.
     * @param value whether signers are hidden from each other on a paid plan, or null to omit
     */
    public void setHideSigners(Boolean value) { hideSigners = value; }

    private Boolean hideSignerCount;

    /** {@return whether signers are also not told how many they are, or null to omit; true requires hidden signers} */
    public Boolean getHideSignerCount() { return hideSignerCount; }

    /**
     * Sets {@code hide_signer_count}. Not available with a digital certificate signer.
     * @param value whether signers are also not told how many they are, or null to omit; true requires hidden signers
     */
    public void setHideSignerCount(Boolean value) { hideSignerCount = value; }

    private Boolean requireSignatureImage;

    /** {@return whether a stored signature image is required, or null to omit the option} */
    public Boolean getRequireSignatureImage() { return requireSignatureImage; }

    /**
     * Requires a signature image for virtual signing, except with a digital certificate.
     * @param value true to require an image, false for normal signing, or null to omit
     */
    public void setRequireSignatureImage(Boolean value) { requireSignatureImage = value; }

    private List<ApproverReference> approvers;

    /** {@return distinct reviewers who must all approve before signing on a paid plan, or null to omit} */
    public List<ApproverReference> getApprovers() { return approvers; }

    /**
     * Sets {@code approvers}.
     * @param value distinct reviewers who must all approve before signing on a paid plan, or null to omit
     */
    public void setApprovers(List<ApproverReference> value) { approvers = value; }

    private Boolean allowHandoff;

    /** {@return whether eligible signers can transfer once on a paid plan, or null to omit} */
    public Boolean getAllowHandoff() { return allowHandoff; }

    /**
     * Sets {@code allow_handoff}.
     * @param value whether eligible signers can transfer once on a paid plan, or null to omit
     */
    public void setAllowHandoff(Boolean value) { allowHandoff = value; }

    private Boolean requireScrollToEnd;

    /** {@return whether each signer must scroll to the end before signing (null omits the option)} */
    public Boolean getRequireScrollToEnd() { return requireScrollToEnd; }

    /**
     * Sets whether each signer must scroll to the end before signing (null omits the option).
     * @param value whether each signer must scroll to the end before signing (null omits the option)
     */
    public void setRequireScrollToEnd(Boolean value) { requireScrollToEnd = value; }

    private String teamId;

    /** {@return the team ID, or null for workspace-wide visibility} */
    public String getTeamId() { return teamId; }

    /**
     * Sets the team that holds the document or envelope.
     * @param teamId team ID, or null for no team
     */
    public void setTeamId(String teamId) { this.teamId = teamId; }

    private byte[] fileData;
    private String fileName;
    private List<SignerEntry> signers;
    private String message;
    private Map<String, Object> metadata;
    private boolean waitForReady = true;
    private String expiresAt;
    private List<String> copyReceivers;
    private String accountId;

    /**
     * Creates an empty document upload-and-signature request.
     */
    public UploadAndRequestSignaturesRequest() {}

    /**
     * Creates a builder for a document upload-and-signature request.
     *
     * @return a new builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Returns the document file data.
     *
     * @return the document file data
     */
    public byte[] getFileData() { return fileData; }

    /**
     * Sets the document file data.
     *
     * @param fileData the document file data
     */
    public void setFileData(byte[] fileData) { this.fileData = fileData; }

    /**
     * Returns the document file name.
     *
     * @return the document file name
     */
    public String getFileName() { return fileName; }

    /**
     * Sets the document file name.
     *
     * @param fileName the document file name
     */
    public void setFileName(String fileName) { this.fileName = fileName; }

    /**
     * Returns the signers.
     *
     * @return the signers
     */
    public List<SignerEntry> getSigners() { return signers; }

    /**
     * Sets the signers.
     *
     * @param signers the signers
     */
    public void setSigners(List<SignerEntry> signers) { this.signers = signers; }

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
     * Returns the metadata.
     *
     * @return the metadata
     */
    public Map<String, Object> getMetadata() { return metadata; }

    /**
     * Sets the metadata.
     *
     * @param metadata optional upload field; the API does not store or return it, so keep your own data
     *                 by document ID
     */
    public void setMetadata(Map<String, Object> metadata) { this.metadata = metadata; }

    /**
     * Returns whether the wait-for-ready flag is enabled.
     *
     * @return true when the wait-for-ready flag is enabled; otherwise false
     */
    public boolean isWaitForReady() { return waitForReady; }

    /**
     * Sets the wait-for-ready flag.
     *
     * @param waitForReady the wait-for-ready flag
     */
    public void setWaitForReady(boolean waitForReady) { this.waitForReady = waitForReady; }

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
     * Represents a signer entry nested in an API request.
     */
    public static class SignerEntry {
        private String name;
        private String email;
        private String whatsappPhoneNumber;
        private String cpf;

        /**
         * Creates an empty signer entry.
         */
        public SignerEntry() {}

        /**
         * Creates a builder for a signer entry.
         *
         * @return a new builder
         */
        public static Builder builder() { return new Builder(); }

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
         * @param phone the WhatsApp phone number in E.164 form
         */
        public void setWhatsappPhoneNumber(String phone) { this.whatsappPhoneNumber = phone; }

        /**
         * Returns the CPF or CNPJ stored through the signer's {@code government_id} update.
         *
         * @return the CPF or CNPJ
         */
        public String getCpf() { return cpf; }

        /**
         * Sets the CPF or CNPJ to persist through the signer's {@code government_id} update.
         *
         * @param cpf the CPF or CNPJ
         */
        public void setCpf(String cpf) { this.cpf = cpf; }

        /**
         * Builder for {@link SignerEntry}.
         */
        public static final class Builder {
            private final SignerEntry entry = new SignerEntry();

            /** Creates an empty builder. */
            public Builder() {}

            /**
             * Sets the name for the object being built.
             *
             * @param name the name
             * @return this builder
             */
            public Builder name(String name) { entry.setName(name); return this; }

            /**
             * Sets the email address for the object being built.
             *
             * @param email the email address
             * @return this builder
             */
            public Builder email(String email) { entry.setEmail(email); return this; }

            /**
             * Sets the WhatsApp phone number for the object being built.
             *
             * @param phone the WhatsApp phone number in E.164 form
             * @return this builder
             */
            public Builder whatsappPhoneNumber(String phone) { entry.setWhatsappPhoneNumber(phone); return this; }

            /**
             * Sets the CPF or CNPJ for the object being built.
             *
             * @param cpf the CPF or CNPJ
             * @return this builder
             */
            public Builder cpf(String cpf) { entry.setCpf(cpf); return this; }

            /**
             * Builds the configured signer entry.
             *
             * @return the configured signer entry
             */
            public SignerEntry build() { return entry; }
        }
    }

    /**
     * Builder for {@link UploadAndRequestSignaturesRequest}.
     */
    public static final class Builder {
        private final UploadAndRequestSignaturesRequest req = new UploadAndRequestSignaturesRequest();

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

        /**
         * Files the document under a team at creation.
         * @param teamId team ID, or null for no team
         * @return this builder
         */
        public Builder teamId(String teamId) { req.setTeamId(teamId); return this; }

        /** Creates an empty builder. */
        public Builder() {}

        /**
         * Sets the document file data for the object being built.
         *
         * @param data the data
         * @return this builder
         */
        public Builder fileData(byte[] data) { req.setFileData(data); return this; }

        /**
         * Sets the document file name for the object being built.
         *
         * @param name the name
         * @return this builder
         */
        public Builder fileName(String name) { req.setFileName(name); return this; }

        /**
         * Sets the signers for the object being built.
         *
         * @param signers the signers
         * @return this builder
         */
        public Builder signers(List<SignerEntry> signers) { req.setSigners(signers); return this; }

        /**
         * Sets the message for the object being built.
         *
         * @param message the message
         * @return this builder
         */
        public Builder message(String message) { req.setMessage(message); return this; }

        /**
         * Sets the metadata for the object being built.
         *
         * @param metadata optional upload field; the API does not store or return it, so keep your own data
     *                 by document ID
         * @return this builder
         */
        public Builder metadata(Map<String, Object> metadata) { req.setMetadata(metadata); return this; }

        /**
         * Sets the wait-for-ready flag for the object being built.
         *
         * @param wait the wait
         * @return this builder
         */
        public Builder waitForReady(boolean wait) { req.setWaitForReady(wait); return this; }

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
         * @param receivers the receivers
         * @return this builder
         */
        public Builder copyReceivers(List<String> receivers) { req.setCopyReceivers(receivers); return this; }

        /**
         * Sets whether each signer must scroll to the end before signing (null omits the option).
         * @param value whether each signer must scroll to the end before signing (null omits the option)
         * @return this builder
         */
        public Builder requireScrollToEnd(Boolean value) { req.setRequireScrollToEnd(value); return this; }

        /**
         * Sets the account ID for the object being built.
         *
         * @param accountId the account ID
         * @return this builder
         */
        public Builder accountId(String accountId) { req.setAccountId(accountId); return this; }

        /**
         * Builds the configured document upload-and-signature request.
         *
         * @return the configured document upload-and-signature request
         */
        public UploadAndRequestSignaturesRequest build() { return req; }
    }
}
