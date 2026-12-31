package com.assinafy.sdk.resources;


import com.assinafy.sdk.Logger;
import com.assinafy.sdk.models.Signer;
import com.assinafy.sdk.exceptions.ApiException;
import com.assinafy.sdk.exceptions.AssinafyException;
import com.assinafy.sdk.exceptions.NetworkException;
import com.assinafy.sdk.exceptions.ValidationException;
import com.assinafy.sdk.http.ApiHttpClient;
import com.assinafy.sdk.models.CostEstimate;
import com.assinafy.sdk.models.Document;
import com.assinafy.sdk.models.DocumentActivity;
import com.assinafy.sdk.models.DocumentStatusInfo;
import com.assinafy.sdk.models.DocumentVerification;
import com.assinafy.sdk.models.PaginatedResult;
import com.assinafy.sdk.models.SigningProgress;
import com.assinafy.sdk.models.Tag;
import com.assinafy.sdk.models.enums.DocumentArtifactName;
import com.assinafy.sdk.models.enums.DocumentStatus;
import com.assinafy.sdk.request.CreateDocumentFromTemplateRequest;
import com.assinafy.sdk.request.ListParams;
import com.assinafy.sdk.request.TemplateSigner;
import com.assinafy.sdk.util.ResponseHandler;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

/** Document upload, retrieval, artifact, template, verification, status, and tag operations. */
public class DocumentResource extends BaseResource {

    private static final long MAX_UPLOAD_BYTES = 25L * 1024 * 1024;

    /** Default artifact for {@link #download(String)} — the signed/certificated PDF. */
    private static final String DEFAULT_ARTIFACT = DocumentArtifactName.CERTIFICATED.getValue();
    private static final String CERTIFICATED = DocumentStatus.CERTIFICATED.getValue();
    private static final Set<String> READY_STATUSES = Set.of(
            "metadata_ready", "pending_signature", "pending_identity_review", "certificating", CERTIFICATED
    );

    private static final Set<String> FAILED_STATUSES = Set.of(
            "failed", "rejected_by_signer", "rejected_by_user", "expired"
    );

    /**
     * Create document operations with a default account and logger.
     *
     * @param http HTTP transport
     * @param defaultAccountId optional default account ID
     * @param logger diagnostic logger
     */
    public DocumentResource(ApiHttpClient http, String defaultAccountId, Logger logger) {
        super(http, defaultAccountId, logger);
    }

    /**
     * Create document operations with a default account and no-op logging.
     *
     * @param http HTTP transport
     * @param defaultAccountId optional default account ID
     */
    public DocumentResource(ApiHttpClient http, String defaultAccountId) {
        super(http, defaultAccountId);
    }

    /**
     * Upload a PDF, DOC, DOCX or ODT and create a document ({@code POST /accounts/{accountId}/documents}). The file
     * must have a supported file extension, be non-empty, and be at most 25 MB. The API validates the document
     * content.
     *
     * <p>Wire contract, payloads and failures: {@link #upload(byte[], String, Map, String)}.</p>
     *
     * @param fileData document bytes
     * @param fileName PDF, DOC, DOCX or ODT file name
     * @return the uploaded document summary
     * @throws com.assinafy.sdk.exceptions.ValidationException if the file is missing, unsupported, or too large
     */
    public Document upload(byte[] fileData, String fileName) {
        return upload(fileData, fileName, null, null);
    }

    /**
     * Upload a PDF, DOC, DOCX or ODT and create a document, with optional document metadata and an explicit account.
     *
     * <p><strong>HTTP:</strong> <code>POST /v1/accounts/{accountId}/documents</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * </ul>
     * <p>Request body: <code>multipart/form-data</code>. Illustrative payload with the documented
     * fields; optional fields may be absent or null.</p>
     * <pre>{
     *   "file": "file.pdf (binary bytes)",
     *   "team_id": "team1"
     * }</pre>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "resource": "document",
     *     "id": "615601fab04c0a3147bb1246",
     *     "account_id": "d199996981dbd199996981db",
     *     "team_id": "team1",
     *     "template_id": null,
     *     "name": "document.pdf",
     *     "status": "metadata_ready",
     *     "artifacts": {
     *       "original": "https://api.assinafy.com.br/v1/documents/doc1/download/original"
     *     },
     *     "is_closed": false,
     *     "signing_url": "https://api.assinafy.com.br/v1/sign/doc1",
     *     "decline_reason": null,
     *     "declined_by": null,
     *     "tags": [
     *       {
     *         "id": "id_example",
     *         "name": "name_example"
     *       }
     *     ],
     *     "assignment": null,
     *     "pages": [
     *       {
     *         "id": "615601faf166d6d1d8e7dc30",
     *         "number": 1,
     *         "height": 2100,
     *         "width": 1275,
     *         "download_url": "https://api.assinafy.com.br/v1/documents/doc1/pages/1a/download"
     *       }
     *     ],
     *     "created_at": "2026-06-03T03:54:16Z",
     *     "updated_at": "2026-06-03T03:54:16Z"
     *   }
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses: 200 The created document; 400 One or more fields failed
     * validation; 401 Missing or invalid credentials; 404 Workspace not found; 500 Unexpected server error. Non-2xx HTTP or
     * numeric envelope statuses raise <code>ApiException</code>; 401/403 raise
     * <code>AuthenticationException</code>, 429 raises <code>RateLimitException</code>, and I/O
     * failures raise <code>NetworkException</code>. Invalid local arguments raise
     * <code>ValidationException</code> before a request.</p>
     *
     * @param fileData  the document bytes (non-empty, ≤ 25 MB)
     * @param fileName  the file name (PDF, DOC, DOCX or ODT)
     * @param metadata  optional multipart field, or {@code null}; the API accepts it but does not store or
     *                  return it, so keep your own data by document ID
     * @param accountId workspace/account ID; falls back to the client default when {@code null}
     * @return the uploaded document summary
     * @throws com.assinafy.sdk.exceptions.ValidationException if the file is invalid
     */
    public Document upload(byte[] fileData, String fileName, Map<String, Object> metadata, String accountId) {
        return upload(fileData, fileName, metadata, accountId, null);
    }

    /**
     * Uploads directly into a team via {@code POST /v1/accounts/{accountId}/documents}.
     * The optional multipart {@code team_id} restricts initial visibility. A disallowed team
     * or plan returns 403. See {@link #upload(byte[], String, Map, String)} for the full payload.
     * @param fileData document bytes
     * @param fileName PDF, DOC, DOCX or ODT name
     * @param metadata optional; not stored by the API, see {@link #upload(byte[], String, Map, String)}
     * @param accountId workspace ID or null for the configured workspace
     * @param teamId destination team ID or null for workspace-wide visibility
     * @return the created document including its team ID
     * @throws ValidationException for invalid file data or IDs
     */
    public Document upload(byte[] fileData, String fileName, Map<String, Object> metadata,
                           String accountId, String teamId) {
        return upload(fileData, fileName, metadata, accountId, teamId, null);
    }

    /**
     * Uploads a document with a key that makes a retry return the first upload.
     * See {@link #upload(byte[], String, Map, String)} for the payload and failures.
     * The key is sent as {@code Idempotency-Key} and belongs to this user or app, workspace and
     * route. A repeat ignores the body. 404 means the document was deleted; 409
     * {@code IdempotencyKeyInUse} means the first request is still running. An OAuth token
     * without {@code documents:read} makes the API ignore the key.
     * @param fileData document bytes
     * @param fileName PDF, DOC, DOCX or ODT name
     * @param metadata optional; not stored by the API, see {@link #upload(byte[], String, Map, String)}
     * @param accountId workspace ID or null for the configured workspace
     * @param teamId destination team ID or null for workspace-wide visibility
     * @param idempotencyKey new key per intended document, or null to omit it
     * @return the created document, or its current state on a repeat request
     * @throws ValidationException for invalid file data, IDs or key
     */
    public Document upload(byte[] fileData, String fileName, Map<String, Object> metadata,
                           String accountId, String teamId, String idempotencyKey) {
        SigningRules.validateIdempotencyKey(idempotencyKey);
        if (teamId != null) requireId(teamId, "Team ID");
        validateUpload(fileData, fileName);
        String id = pathSegment(accountId(accountId), "Account ID");
        String metadataJson = metadata == null ? null : serialise(metadata);
        logInfo("Uploading document", Map.of("size", fileData.length, "hasMetadata", metadata != null));
        Document document = call("Document upload failed",
                () -> http.postMultipart("/accounts/" + id + "/documents", fileName, fileData, fileName, metadataJson, teamId,
                        idempotencyKey),
                Document.class);
        if (document == null || document.getId() == null || document.getId().isBlank()) {
            throw new AssinafyException("Upload succeeded but no document ID was returned");
        }
        logInfo("Document uploaded", Map.of("documentId", document.getId()));
        return document;
    }

    /**
     * List documents in the default account with default paging.
     *
     * <p>Wire contract, payloads and failures: {@link #list(ListParams, String)}.</p>
     *
     * @return matching documents and pagination metadata
     */
    public PaginatedResult<Document> list() {
        return list(new ListParams(), null);
    }

    /**
     * List documents in the default account.
     *
     * <p>Wire contract, payloads and failures: {@link #list(ListParams, String)}.</p>
     *
     * @param params paging and filtering parameters, or {@code null}
     * @return matching documents and pagination metadata
     */
    public PaginatedResult<Document> list(ListParams params) {
        return list(params, null);
    }

    /**
     * List documents in an explicit or default account.
     *
     * <p><strong>HTTP:</strong> <code>GET /v1/accounts/{accountId}/documents</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>status</code> (query, optional): Match any comma-separated status, such as {@code pending_signature,certificated}.</li>
     * <li><code>method</code> (query, optional): Signature method filter, <code>virtual</code> or
     * <code>collect</code>.</li>
     * <li><code>search</code> (query, optional): Partial match on document.name, signer.full_name, signer.email.</li>
     * <li><code>tags</code> (query, optional): Comma-separated tag IDs; returns documents having ALL listed tags.</li>
     * <li><code>sort</code> (query, optional): Sort by <code>name</code> or <code>updated_at</code>.</li>
     * <li><code>page</code> (query, optional): Page number.</li>
     * <li><code>per-page</code> (query, optional): 20 by default, at most 50; a larger value returns 50.</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": [
     *     {
     *       "resource": "document",
     *       "id": "615601fab04c0a3147bb1246",
     *       "account_id": "d199996981dbd199996981db",
     *       "template_id": null,
     *       "name": "document.pdf",
     *       "status": "metadata_ready",
     *       "artifacts": {
     *         "original": "https://api.assinafy.com.br/v1/documents/doc1/download/original"
     *       },
     *       "is_closed": false,
     *       "signing_url": "https://api.assinafy.com.br/v1/sign/doc1",
     *       "decline_reason": null,
     *       "declined_by": null,
     *       "tags": [
     *         {
     *           "id": "id_example",
     *           "name": "name_example"
     *         }
     *       ],
     *       "assignment": null,
     *       "pages": [
     *         {
     *           "id": "615601faf166d6d1d8e7dc30",
     *           "number": 1,
     *           "height": 2100,
     *           "width": 1275,
     *           "download_url": "https://api.assinafy.com.br/v1/documents/doc1/pages/1a/download"
     *         }
     *       ],
     *       "created_at": "2026-06-03T03:54:16Z",
     *       "updated_at": "2026-06-03T03:54:16Z"
     *     }
     *   ]
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses: 200 A page of documents; 400 <code>envelope_id</code> refused as
     * sent: not text, an entry of <code>errors</code>; 401 Missing or invalid credentials; 403
     * Authenticated but not allowed to perform this action; 404 The workspace does not exist; 500
     * Unexpected server error. Non-2xx HTTP or numeric envelope statuses raise
     * <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param params paging and filtering parameters, or {@code null}
     * @param accountId explicit account ID, or {@code null} for the default
     * @return matching documents and pagination metadata
     * @throws ValidationException if the {@code method} filter is not {@code virtual} or {@code collect}
     */
    public PaginatedResult<Document> list(ListParams params, String accountId) {
        String id = pathSegment(accountId(accountId), "Account ID");
        Map<String, Object> queryParams = params != null ? params.toQueryParams() : Map.of();
        if (queryParams.get("method") instanceof String method) SigningRules.validateMethod(method);
        return callList("Failed to list documents", () -> http.get("/accounts/" + id + "/documents", queryParams), Document.class);
    }

    /**
     * Fetch full document details, including the assignment.
     *
     * <p><strong>HTTP:</strong> <code>GET /v1/documents/{documentId}</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>documentId</code> (path, required): Document ID.</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "resource": "document",
     *     "id": "615601fab04c0a3147bb1246",
     *     "account_id": "d199996981dbd199996981db",
     *     "template_id": null,
     *     "name": "document.pdf",
     *     "status": "metadata_ready",
     *     "artifacts": {
     *       "original": "https://api.assinafy.com.br/v1/documents/doc1/download/original"
     *     },
     *     "is_closed": false,
     *     "signing_url": "https://api.assinafy.com.br/v1/sign/doc1",
     *     "decline_reason": null,
     *     "declined_by": null,
     *     "tags": [
     *       {
     *         "id": "id_example",
     *         "name": "name_example"
     *       }
     *     ],
     *     "assignment": null,
     *     "pages": [
     *       {
     *         "id": "615601faf166d6d1d8e7dc30",
     *         "number": 1,
     *         "height": 2100,
     *         "width": 1275,
     *         "download_url": "https://api.assinafy.com.br/v1/documents/doc1/pages/1a/download"
     *       }
     *     ],
     *     "created_at": "2026-06-03T03:54:16Z",
     *     "updated_at": "2026-06-03T03:54:16Z"
     *   }
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses: 200 The document; 400 With a signer access code: the signer's
     * step has not started yet (sequential signing); 401 Missing or invalid credentials; 403
     * Authenticated but not allowed to perform this action; 404 The requested resource does not
     * exist; 410 With a signer access code: the code is closed, because its signer finished (for a
     * document of an envelope, every document of it they are on) more than 30 minutes ago. It still
     * shows the signer's status and asks for the certified copy (<code>GET /v1/sign</code>); 500
     * Unexpected server error. Non-2xx HTTP or numeric envelope statuses raise
     * <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param documentId document ID
     * @return expanded document details
     */
    public Document details(String documentId) {
        String id = pathSegment(documentId, "Document ID");
        return call("Failed to fetch document details", () -> http.get("/documents/" + id), Document.class);
    }

    /**
     * Reads document details with optional envelope membership.
     * {@code GET /v1/documents/{documentId}?expand=envelope_id,envelope}, no body.
     * Payload and failures follow {@link #details(String)}; data also contains nullable
     * {@code envelope_id} and {@code envelope: {id, name}}.
     * @param documentId document ID
     * @param includeEnvelope whether to include envelope membership
     * @return document details
     */
    public Document details(String documentId, boolean includeEnvelope) {
        if (!includeEnvelope) return details(documentId);
        String path = "/documents/" + pathSegment(documentId, "Document ID");
        return call("Failed to fetch document details", () -> http.get(path, Map.of("expand", "envelope_id,envelope")), Document.class);
    }

    /**
     * Fetch full document details as an alias for {@link #details(String)}.
     *
     * <p>Wire payloads and HTTP failures follow {@link #details(String)}.</p>
     *
     * @param documentId document ID
     * @return expanded document details
     */
    public Document get(String documentId) {
        return details(documentId);
    }

    /**
     * Rename a document ({@code PATCH /documents/{documentId}} with body {@code {"name": ...}}) and
     * return the updated document.
     *
     * <p><strong>HTTP:</strong> <code>PATCH /v1/documents/{documentId}</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>documentId</code> (path, required): Document ID.</li>
     * </ul>
     * <p>Request body: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "name": "Service agreement.pdf"
     * }</pre>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "resource": "document",
     *     "id": "615601fab04c0a3147bb1246",
     *     "account_id": "d199996981dbd199996981db",
     *     "template_id": null,
     *     "name": "document.pdf",
     *     "status": "metadata_ready",
     *     "artifacts": {
     *       "original": "https://api.assinafy.com.br/v1/documents/doc1/download/original"
     *     },
     *     "is_closed": false,
     *     "signing_url": "https://api.assinafy.com.br/v1/sign/doc1",
     *     "decline_reason": null,
     *     "declined_by": null,
     *     "tags": [
     *       {
     *         "id": "id_example",
     *         "name": "name_example"
     *       }
     *     ],
     *     "assignment": null,
     *     "pages": [
     *       {
     *         "id": "615601faf166d6d1d8e7dc30",
     *         "number": 1,
     *         "height": 2100,
     *         "width": 1275,
     *         "download_url": "https://api.assinafy.com.br/v1/documents/doc1/pages/1a/download"
     *       }
     *     ],
     *     "created_at": "2026-06-03T03:54:16Z",
     *     "updated_at": "2026-06-03T03:54:16Z"
     *   }
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses: 200 The updated document; 400 One or more fields failed
     * validation; 401 Missing or invalid credentials; 404 The requested resource does not exist;
     * 500 Unexpected server error. Non-2xx HTTP or numeric envelope statuses raise
     * <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param documentId document ID
     * @param newName nonblank replacement name
     * @return the updated document
     * @throws com.assinafy.sdk.exceptions.ValidationException if {@code newName} is blank
     */
    public Document rename(String documentId, String newName) {
        String id = pathSegment(documentId, "Document ID");
        requireText(newName, "Document name", 255);
        String json = serialise(Map.of("name", newName));
        return call("Failed to rename document", () -> http.patch("/documents/" + id, json), Document.class);
    }

    /**
     * Lightweight document search ({@code GET /accounts/{accountId}/documents/search}), returning a
     * compact representation without expanded assignments or pages. Honors {@code search},
     * {@code status}, and paging via {@link ListParams}.
     *
     * <p>Wire contract, payloads and failures: {@link #search(ListParams, String)}.</p>
     *
     * @param params search, status, envelope, sorting, expansion and paging options, or {@code null}
     * @return matching compact documents and pagination metadata
     */
    public PaginatedResult<Document> search(ListParams params) {
        return search(params, null);
    }

    /**
     * Search documents in an explicit or default account.
     *
     * <p><strong>HTTP:</strong> <code>GET /v1/accounts/{accountId}/documents/search</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>search</code> (query, optional): Search term.</li>
     * <li><code>status</code> (query, optional): Match any comma-separated status.</li>
     * <li><code>method</code> (query, optional): {@code virtual} or {@code collect}.</li>
     * <li><code>tags</code> (query, optional): Match all comma-separated tag IDs.</li>
     * <li><code>expand</code> (query, optional): use {@code extra("expand", "awaiting_certification")}
     * to distinguish a fully signed document queued for certification from other pending signatures.</li>
     * <li><code>envelope_id</code> (query, optional): restrict to one envelope.</li>
     * <li><code>sort</code> (query, optional): name or updated_at, prefix with - for descending.</li>
     * <li><code>page</code> (query, optional): Page number.</li>
     * <li><code>per-page</code> (query, optional): 20 by default, at most 50; a larger value returns 50.</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": [
     *     {
     *       "resource": "document",
     *       "id": "615601fab04c0a3147bb1246",
     *       "account_id": "d199996981dbd199996981db",
     *       "template_id": null,
     *       "name": "document.pdf",
     *       "status": "metadata_ready",
     *       "awaiting_certification": false,
     *       "artifacts": {
     *         "original": "https://api.assinafy.com.br/v1/documents/doc1/download/original"
     *       },
     *       "is_closed": false,
     *       "signing_url": "https://api.assinafy.com.br/v1/sign/doc1",
     *       "decline_reason": null,
     *       "declined_by": null,
     *       "tags": [
     *         {
     *           "id": "id_example",
     *           "name": "name_example"
     *         }
     *       ],
     *       "assignment": null,
     *       "pages": [
     *         {
     *           "id": "615601faf166d6d1d8e7dc30",
     *           "number": 1,
     *           "height": 2100,
     *           "width": 1275,
     *           "download_url": "https://api.assinafy.com.br/v1/documents/doc1/pages/1a/download"
     *         }
     *       ],
     *       "created_at": "2026-06-03T03:54:16Z",
     *       "updated_at": "2026-06-03T03:54:16Z"
     *     }
     *   ]
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses: 200 Matching documents; 400 <code>envelope_id</code> refused as
     * sent: not text, an entry of <code>errors</code>; 401 Missing or invalid credentials; 403
     * Authenticated but not allowed to perform this action; 404 The workspace does not exist; 500
     * Unexpected server error. Non-2xx HTTP or numeric envelope statuses raise
     * <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param params search, status, envelope, sorting, expansion and paging options, or {@code null}
     * @param accountId explicit account ID, or {@code null} for the default
     * @return matching compact documents and pagination metadata
     */
    public PaginatedResult<Document> search(ListParams params, String accountId) {
        String id = pathSegment(accountId(accountId), "Account ID");
        Map<String, Object> queryParams = params != null ? params.toQueryParams() : Map.of();
        if (queryParams.get("method") instanceof String method) SigningRules.validateMethod(method);
        return callList("Failed to search documents",
                () -> http.get("/accounts/" + id + "/documents/search", queryParams),
                Document.class);
    }

    /**
     * Poll until a document is ready, using a 30-second timeout and 2-second interval.
     *
     * <p>Wire payloads and HTTP failures follow {@link #details(String)}.</p>
     *
     * @param documentId document ID
     * @return the first ready document state
     */
    public Document waitUntilReady(String documentId) {
        return waitUntilReady(documentId, 30_000, 2_000);
    }

    /**
     * Poll {@link #details(String)} until the document reaches a ready status
     * ({@code metadata_ready}, {@code pending_signature}, {@code pending_identity_review},
     * {@code certificating} or {@code certificated}). The first attempt
     * is immediate. The polling deadline is checked between attempts and therefore cannot preempt
     * an in-flight transport call.
     *
     * <p>Wire payloads and HTTP failures follow {@link #details(String)}.</p>
     *
     * @param documentId document ID
     * @param maxWaitMs maximum polling budget in milliseconds
     * @param pollIntervalMs delay between status checks
     * @return the first ready document state
     * @throws com.assinafy.sdk.exceptions.ValidationException if the document enters a failed status or the wait times out
     */
    public Document waitUntilReady(String documentId, long maxWaitMs, long pollIntervalMs) {
        String id = requireId(documentId, "Document ID");
        if (maxWaitMs <= 0) throw new ValidationException("Maximum wait must be greater than zero");
        if (pollIntervalMs <= 0) throw new ValidationException("Poll interval must be greater than zero");
        long timeoutNanos = TimeUnit.MILLISECONDS.toNanos(maxWaitMs);
        long start = System.nanoTime();
        int attempts = 0;
        logInfo("Waiting for document to be ready", Map.of("documentId", id, "maxWaitMs", maxWaitMs));

        while (true) {
            attempts++;
            try {
                Document details = this.details(id);
                String status = details.getStatus() != null ? details.getStatus() : "unknown";
                logDebug("Document status check", Map.of("attempts", attempts, "status", status));
                if (READY_STATUSES.contains(status)) return details;
                if (FAILED_STATUSES.contains(status)) {
                    throw new ValidationException("Document processing failed with status: " + status, Map.of("status", status));
                }
            } catch (ApiException e) {
                if (e.getStatusCode() != 404 && e.getStatusCode() < 500) throw e;
                logWarn("API error checking document status", Map.of("statusCode", e.getStatusCode()));
            } catch (NetworkException e) {
                logWarn("Network error checking document status", Map.of());
            }
            long remaining = timeoutNanos - (System.nanoTime() - start);
            if (remaining <= 0) break;
            sleep(Math.min(remaining, TimeUnit.MILLISECONDS.toNanos(pollIntervalMs)));
        }
        throw new ValidationException("Timeout waiting for document to be ready", Map.of("documentId", id, "attempts", attempts));
    }

    /**
     * Download the default certificated artifact as bytes.
     *
     * <p>Wire contract, payloads and failures: {@link #download(String, String)}.</p>
     *
     * @param documentId document ID
     * @return artifact bytes
     */
    public byte[] download(String documentId) {
        return download(documentId, DEFAULT_ARTIFACT);
    }

    /**
     * Download a document artifact as bytes ({@code GET /documents/{id}/download/{artifact}}).
     *
     * <p>The request accepts any media type ({@code Accept: }{@literal *}/{@literal *}) because artifacts may be PDFs,
     * ZIP bundles, or other documented binary formats.
     *
     * <p><strong>HTTP:</strong> <code>GET /v1/documents/{documentId}/download/{artifactName}</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>documentId</code> (path, required): Document ID.</li>
     * <li><code>artifactName</code> (path, required): Artifact type.</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>application/pdf</code>, raw artifact bytes.</p>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses: 200 The artifact binary; 400 With a signer access code: the
     * signer's step has not started yet (sequential signing); 401 Missing or invalid credentials;
     * 403 A signer access code asked for an artifact other than <code>original</code>; or, with a
     * user's token or key, a deactivated membership, a role or an OAuth scope refuses it; 404 The
     * requested resource does not exist; 410 With a signer access code: the code is closed, because
     * its signer finished (for a document of an envelope, every document of it they are on) more
     * than 30 minutes ago. It still shows the signer's status and asks for the certified copy
     * (<code>GET /v1/sign</code>); 500 Unexpected server error. Non-2xx HTTP or numeric envelope
     * statuses raise <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>,
     * 429 raises <code>RateLimitException</code>, and I/O failures raise
     * <code>NetworkException</code>. Invalid local arguments raise <code>ValidationException</code>
     * before a request.</p>
     *
     * @param documentId document ID
     * @param artifactName one of {@code original}, {@code certificated}, {@code certificate-page},
     *                     {@code pades}, or {@code bundle}; defaults to {@code certificated} when
     *                     {@code null}
     * @return artifact bytes
     * @throws ValidationException if the artifact name is not a documented value
     * @throws com.assinafy.sdk.exceptions.ApiException if the artifact is unavailable or the document is missing
     */
    public byte[] download(String documentId, String artifactName) {
        String id = pathSegment(documentId, "Document ID");
        String artifact = requireArtifactName(artifactName != null ? artifactName : DEFAULT_ARTIFACT);
        return callBinary("Failed to download document",
                () -> http.getBinary("/documents/" + id + "/download/" + artifact, "*/*"));
    }

    /**
     * Download a document thumbnail.
     *
     * <p><strong>HTTP:</strong> <code>GET /v1/documents/{documentId}/thumbnail</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>documentId</code> (path, required): Document ID.</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>image/*</code>, raw artifact bytes.</p>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses: 200 The thumbnail image; 304 Not modified: the
     * <code>If-None-Match</code> or <code>If-Modified-Since</code> sent matches the page. No body;
     * 400 With a signer access code: the signer's step has not started yet (sequential signing);
     * 401 Missing or invalid credentials; 403 Authenticated but not allowed to perform this action;
     * 404 The requested resource does not exist; 410 With a signer access code: the code is closed,
     * because its signer finished (for a document of an envelope, every document of it they are on)
     * more than 30 minutes ago. It still shows the signer's status and asks for the certified copy
     * (<code>GET /v1/sign</code>); 500 Unexpected server error; 503 With
     * <code>artifact=certificated</code>: another request was still rendering the page after 30
     * seconds, or the API was already rendering as many pages as it allows at once. Try again after
     * the <code>Retry-After</code> seconds. Non-2xx HTTP or numeric envelope statuses raise
     * <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param documentId document ID
     * @return thumbnail bytes
     */
    public byte[] thumbnail(String documentId) {
        String id = pathSegment(documentId, "Document ID");
        return callBinary("Failed to download document thumbnail", () -> http.getBinary("/documents/" + id + "/thumbnail"));
    }

    /**
     * Download one rendered document page.
     *
     * <p><strong>HTTP:</strong> <code>GET /v1/documents/{documentId}/pages/{pageId}/download</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>documentId</code> (path, required): Document ID.</li>
     * <li><code>pageId</code> (path, required): The page ID.</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>image/*</code>, raw artifact bytes.</p>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses: 200 The page image; 304 Not modified: the
     * <code>If-None-Match</code> or <code>If-Modified-Since</code> sent matches the page. No body;
     * 400 With a signer access code: the signer's step has not started yet (sequential signing);
     * 401 Missing or invalid credentials; 403 Authenticated but not allowed to perform this action;
     * 404 The requested resource does not exist; 410 With a signer access code: the code is closed,
     * because its signer finished (for a document of an envelope, every document of it they are on)
     * more than 30 minutes ago. It still shows the signer's status and asks for the certified copy
     * (<code>GET /v1/sign</code>); 500 Unexpected server error; 503 With
     * <code>artifact=certificated</code>: another request was still rendering the page after 30
     * seconds, or the API was already rendering as many pages as it allows at once. Try again after
     * the <code>Retry-After</code> seconds. Non-2xx HTTP or numeric envelope statuses raise
     * <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param documentId document ID
     * @param pageId page ID
     * @return rendered page bytes
     */
    public byte[] downloadPage(String documentId, String pageId) {
        String docId = pathSegment(documentId, "Document ID");
        String pid = pathSegment(pageId, "Page ID");
        return callBinary("Failed to download page", () -> http.getBinary("/documents/" + docId + "/pages/" + pid + "/download"));
    }

    /**
     * List a document's activity log.
     *
     * <p><strong>HTTP:</strong> <code>GET /v1/documents/{documentId}/activities</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>documentId</code> (path, required): Document ID.</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": [
     *     {
     *       "id": 4,
     *       "event": "assignment_created",
     *       "message": "Assignment created by John Smith.",
     *       "payload": null,
     *       "origin": null,
     *       "created_at": "2022-07-19T19:28:13Z"
     *     }
     *   ]
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses: 200 Document activities; 401 Missing or invalid credentials; 403
     * Authenticated but not allowed to perform this action; 404 The document is not in the
     * workspace; 500 Unexpected server error. Non-2xx HTTP or numeric envelope statuses raise
     * <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param documentId document ID
     * @return activity entries, or an empty list when the response contains no data
     */
    public List<DocumentActivity> activities(String documentId) {
        return activities(documentId, null).getData();
    }

    /**
     * List document activities with sorting and pagination ({@code GET
     * /v1/documents/{documentId}/activities}).
     *
     * <p>The response data contains activity {@code id}, {@code event}, human-readable
     * {@code message}, event-specific {@code payload}, request {@code origin}, and
     * {@code created_at}. Use {@code sort}, {@code page}, and {@code per-page}; pagination metadata
     * comes from the standard response headers.</p>
     *
     * <p>Wire payloads and HTTP failures follow {@link #activities(String)}.</p>
     *
     * @param documentId document ID
     * @param params sorting and pagination parameters, or {@code null}
     * @return activity entries and pagination metadata
     * @throws ValidationException if sort is not {@code id} or {@code -id}
     */
    public PaginatedResult<DocumentActivity> activities(String documentId, ListParams params) {
        String id = pathSegment(documentId, "Document ID");
        Map<String, Object> query = params != null ? params.toQueryParams() : Map.of();
        requireActivitySort(query);
        return callList("Failed to fetch document activities",
                () -> http.get("/documents/" + id + "/activities", query),
                DocumentActivity.class);
    }

    /**
     * Delete a document. Only a document in a deletable status can be removed (see
     * {@link #getStatuses()}). A document out for signature or held for an identity review is
     * cancelled first, exactly as {@link #cancel(String)} cancels it; use that method to cancel and
     * keep it. A document of an envelope, or one taken out of it, cannot be deleted while any of the
     * envelope's documents is open: cancel the envelope first.
     *
     * <p><strong>HTTP:</strong> <code>DELETE /v1/documents/{documentId}</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>documentId</code> (path, required): Document ID.</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": []
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses: 200 Document deleted; 400 The document is certificated, or still
     * being uploaded or processed; 401 Missing or invalid credentials; 403 Authenticated but not
     * allowed to perform this action; 404 The requested resource does not exist; 409 The document
     * belongs to an envelope that is still open (<code>EnvelopeOpen</code>); 500 Unexpected server
     * error. {@link com.assinafy.sdk.exceptions.ApiException#getCode()} returns the refusal code
     * when the API sends one. Non-2xx HTTP or numeric envelope statuses raise
     * <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param documentId document ID
     */
    public void delete(String documentId) {
        delete(documentId, false);
    }

    /**
     * DELETE /v1/documents/{documentId} with an optional {@code unassigned_only=true} query.
     * No request body. Discards {@code {"status":200,"message":"","data":[]}}.
     * The guard refuses to cancel any assignment. A pending scheduled send does not count
     * as an assignment and will fail if its document is deleted.
     * @param documentId document ID
     * @param unassignedOnly if true, require the document to have no assignment
     * @throws ValidationException for an invalid ID
     * @throws com.assinafy.sdk.exceptions.ApiException on 409 DocumentAssigned or the failures in {@link #delete(String)}
     */
    public void delete(String documentId, boolean unassignedOnly) {
        String path = "/documents/" + pathSegment(documentId, "Document ID")
                + (unassignedOnly ? "?unassigned_only=true" : "");
        callVoid("Failed to delete document", () -> http.delete(path));
    }

    /**
     * Cancel a document and keep it. A document out for signature ({@code pending_signature}) or held
     * for an identity review ({@code pending_identity_review}) moves to {@code rejected_by_user}.
     * The API notifies the owner and previously invited signers and keeps the files and history.
     * A document every signer has signed cannot be cancelled because certification
     * is underway or done. A document of an open envelope cannot be cancelled on its own: cancel the
     * envelope with {@link EnvelopeResource#cancel(String)} or remove the document from it with
     * {@link EnvelopeResource#removeDocument(String, String)}, which cancels and keeps it.
     *
     * <p><strong>HTTP:</strong> <code>PUT /v1/documents/{documentId}/cancel</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>documentId</code> (path, required): Document ID.</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>application/json</code>. The {@code data} member is the full
     * {@link Document}; abbreviated:</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "resource": "document",
     *     "id": "615601fab04c0a3147bb1246",
     *     "account_id": "d199996981dbd199996981db",
     *     "name": "contract.pdf",
     *     "status": "rejected_by_user",
     *     "is_closed": true,
     *     "decline_reason": null,
     *     "assignment": { "resource": "assignment", "id": "615606ef81d199996981dbce" },
     *     "created_at": "2026-06-03T03:54:16Z",
     *     "updated_at": "2026-06-03T04:10:02Z"
     *   }
     * }</pre>
     * <p>Documented HTTP statuses: 200 The cancelled document; 400 The document is not out for
     * signature or held for an identity review; 401 Missing or invalid credentials; 403
     * Authenticated but not allowed to perform this action; 404 The requested resource does not
     * exist; 409 The document belongs to an envelope that is still open
     * (<code>EnvelopeOpen</code>), or every signer has signed it: it is being certificated or
     * already is (<code>DocumentClosed</code>); 500 Unexpected server error. {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the refusal code when the API
     * sends one. Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; 401/403
     * raise <code>AuthenticationException</code>, 429 raises <code>RateLimitException</code>, and
     * I/O failures raise <code>NetworkException</code>. Invalid local arguments raise
     * <code>ValidationException</code> before a request.</p>
     *
     * @param documentId document ID
     * @return the cancelled document
     */
    public Document cancel(String documentId) {
        String id = pathSegment(documentId, "Document ID");
        return call("Failed to cancel document", () -> http.put("/documents/" + id + "/cancel", null),
                Document.class);
    }

    /**
     * Create a document from a template in the default account. See the account-aware overload for
     * the signer validation rules.
     *
     * <p>Wire contract, payloads and failures: {@link #createFromTemplate(String,
     * CreateDocumentFromTemplateRequest, String)}.</p>
     *
     * @param templateId template ID
     * @param request signer assignments and document settings
     * @return the created document
     * @throws ValidationException for invalid signer selection, roles, delivery methods,
     *         steps, editor fields or tag names
     */
    public Document createFromTemplate(String templateId, CreateDocumentFromTemplateRequest request) {
        return createFromTemplate(templateId, request, null);
    }

    /**
     * Create a document from a template in an explicit or default account. At least one template
     * signer is required, and each signer needs a nonblank role plus either an existing signer ID
     * or an email that the API can reuse or create; name and E.164 WhatsApp number are optional
     * creation fields. Optional {@code sign_as} sets the signing capacity. Copy receivers ignore it.
     * On paid plans, {@code hide_signers: true} hides the signers from each other in messages,
     * signer responses and certified copies. {@code hide_signer_count: true} also hides how many
     * there are and needs {@code hide_signers: true}. Neither accepts a {@code DigitalCertificate}
     * signer. The sender, approvers and copy receivers still see everything.
     * With {@code require_signature_image: true}, virtual signers need a stored signature
     * image unless they use a digital certificate. Tag names may contain at most 64 Unicode
     * characters after trimming and collapsing whitespace.
     * A filed template determines the team for new documents. Omit {@code team_id} or match that team.
     * Verification methods
     * are {@code Email}, {@code Whatsapp}, {@code DigitalCertificate}, {@code IdDocumentFaceMatchBasic}
     * or {@code Bypass} (needs the {@code VerificationBypass} signing feature); notification methods,
     * when supplied, may be empty, but every element must be {@code Email} or {@code Whatsapp} ({@code Bypass} is also accepted
     * for a Bypass signer); at
     * most one method is permitted per signer. A supplied step must be positive; the API checks the
     * order as a whole, because copy-receiver roles take no step. Each {@code editor_fields} entry
     * needs a string {@code field_id} and a {@code value}: nonempty text, a number, or
     * {@code true} for a checkbox.
     * {@code DigitalCertificate} is supported for a
     * virtual template with no placed signer fields; the API returns 400 when the template derives
     * a collect assignment.
     *
     * <p><strong>HTTP:</strong> <code>POST /v1/accounts/{accountId}/templates/{templateId}/documents</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>templateId</code> (path, required): The template ID.</li>
     * </ul>
     * <p>Request body: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "require_signature_image": true,
     *   "hide_signers": true,
     *   "hide_signer_count": false,
     *   "signers": [
     *     {
     *       "role_id": "fa8c14f32d732271e071998246e",
     *       "sign_as": "Witness",
     *       "name": "Maria Silva",
     *       "email": "maria@example.invalid",
     *       "whatsapp_phone_number": "+15555550123",
     *       "verification_method": "Email",
     *       "notification_methods": [
     *         "Email"
     *       ],
     *       "step": 1
     *     }
     *   ],
     *   "editor_fields": [
     *     {
     *       "field_id": "fa8c14f3af99d2846d1789de4ba",
     *       "value": "Field value"
     *     }
     *   ],
     *   "team_id": "team1",
     *   "name": "sample-contract-one-page.pdf",
     *   "message": "Message to the signers",
     *   "expires_at": "2030-10-05T12:00:00Z",
     *   "tags": [
     *     "tags_example"
     *   ]
     * }</pre>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "resource": "document",
     *     "id": "615601fab04c0a3147bb1246",
     *     "account_id": "d199996981dbd199996981db",
     *     "template_id": null,
     *     "name": "document.pdf",
     *     "status": "metadata_ready",
     *     "artifacts": {
     *       "original": "https://api.assinafy.com.br/v1/documents/doc1/download/original"
     *     },
     *     "is_closed": false,
     *     "signing_url": "https://api.assinafy.com.br/v1/sign/doc1",
     *     "decline_reason": null,
     *     "declined_by": null,
     *     "tags": [
     *       {
     *         "id": "id_example",
     *         "name": "name_example"
     *       }
     *     ],
     *     "assignment": null,
     *     "pages": [
     *       {
     *         "id": "615601faf166d6d1d8e7dc30",
     *         "number": 1,
     *         "height": 2100,
     *         "width": 1275,
     *         "download_url": "https://api.assinafy.com.br/v1/documents/doc1/pages/1a/download"
     *       }
     *     ],
     *     "created_at": "2026-06-03T03:54:16Z",
     *     "updated_at": "2026-06-03T03:54:16Z"
     *   }
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses: 200 The created document; 400 The request was rejected because
     * of its current state or invalid input; 401 Missing or invalid credentials; 403 The free
     * workspace exceeds three signers (<code>FreePlanSignerLimit</code>), the plan lacks a
     * verification or notification method sent (<code>PlanRestricted</code>), or an OAuth app's
     * token lacks <code>documents:write</code> (<code>InsufficientScope</code>); also a deactivated
     * membership or a role; 404 The requested resource does not exist; 409 The request costs more
     * than <code>max_total_credits</code> (<code>CreditCeilingExceeded</code>), or another request
     * with this <code>Idempotency-Key</code> is still running (<code>IdempotencyKeyInUse</code>);
     * 429 A free workspace's daily signer e-mail limit is used up
     * (<code>FreePlanEmailLimit</code>), even when the request sends no notification; the
     * <code>Retry-After</code> header gives the seconds to wait and nothing is created or charged;
     * 500 Unexpected server error. {@link com.assinafy.sdk.exceptions.ApiException#getCode()}
     * returns the refusal code when the API sends one. Non-2xx HTTP or numeric envelope statuses
     * raise <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429
     * raises <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param templateId template ID
     * @param request signer assignments and document settings
     * @param accountId explicit account ID, or {@code null} for the default
     * @return the created document
     * @throws ValidationException for invalid signer selection, roles, delivery methods,
     *         steps, editor fields or tag names
     */
    public Document createFromTemplate(String templateId, CreateDocumentFromTemplateRequest request, String accountId) {
        return createFromTemplate(templateId, request, accountId, null);
    }

    /**
     * Creates a template document with a key that makes an explicit retry return the same document.
     * Wire payloads and failures follow {@link #createFromTemplate(String, CreateDocumentFromTemplateRequest, String)}.
     * The key is sent as {@code Idempotency-Key}; 409 means the key is in use or the credit ceiling
     * was exceeded. A deleted keyed document answers 404; a failed one retains the key.
     * @param templateId template ID
     * @param request template document payload
     * @param accountId explicit account ID, or null for the default
     * @param idempotencyKey new key per intended document, or null to omit it
     * @return the created document, initially uploaded with a null assignment
     * @throws ValidationException if the key or payload is invalid
     */
    public Document createFromTemplate(String templateId, CreateDocumentFromTemplateRequest request,
                                       String accountId, String idempotencyKey) {
        SigningRules.validateIdempotencyKey(idempotencyKey);
        String tmplId = pathSegment(templateId, "Template ID");
        String accId = pathSegment(accountId(accountId), "Account ID");
        String json = serialise(templatePayload(request, false));
        logInfo("Creating document from template", Map.of("templateId", tmplId, "accountId", accId));
        return call("Failed to create document from template",
                () -> http.post("/accounts/" + accId + "/templates/" + tmplId + "/documents", json, idempotencyKey),
                Document.class);
    }

    /**
     * Estimate the cost of creating a document from a template in the default account.
     *
     * <p>The estimate sends each signer's role, capacity, delivery methods, embedded flag and step,
     * plus the signature-image and hidden-signer flags. It requires nonblank role IDs and omits
     * signer contact data and other creation-only document settings.
     *
     * <p>Wire contract, payloads and failures: {@link #estimateCostFromTemplate(String,
     * CreateDocumentFromTemplateRequest, String)}.</p>
     *
     * @param templateId template ID
     * @param request template signer estimate inputs
     * @return the cost breakdown
     * @throws ValidationException if no valid template signer roles are supplied or a delivery
     *         method is invalid
     */
    public Map<String, Object> estimateCostFromTemplate(String templateId, CreateDocumentFromTemplateRequest request) {
        return estimateCostFromTemplate(templateId, request, null);
    }

    /**
     * Return a typed template-document cost estimate for the default account.
     *
     * <p>Wire contract, payloads and failures: {@link #estimateCostFromTemplateTyped(String,
     * CreateDocumentFromTemplateRequest, String)}.</p>
     *
     * @param templateId template ID
     * @param request template signer estimate inputs
     * @return the typed cost breakdown
     * @throws ValidationException if no valid template signer roles are supplied or a delivery
     *         method is invalid
     */
    public CostEstimate estimateCostFromTemplateTyped(String templateId, CreateDocumentFromTemplateRequest request) {
        return estimateCostFromTemplateTyped(templateId, request, null);
    }

    /**
     * Estimate the cost of creating a document from a template in an explicit or default account.
     *
     * <p>The estimate sends each signer's role, capacity, delivery methods, embedded flag and step.
     * It requires nonblank role IDs and omits signer contact data and other creation-only document
     * settings. Certificate cost can be estimated; actual template creation accepts it only when
     * the template is virtual. {@code require_signature_image}, {@code hide_signers} and
     * {@code hide_signer_count} are checked as on creation and do not affect cost.
     *
     * <p><strong>HTTP:</strong> <code>POST
     * /v1/accounts/{accountId}/templates/{templateId}/documents/estimate-cost</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>templateId</code> (path, required): The template ID.</li>
     * </ul>
     * <p>Request body: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "require_signature_image": true,
     *   "hide_signers": true,
     *   "hide_signer_count": false,
     *   "signers": [
     *     {
     *       "role_id": "fa8c14f32d732271e071998246e",
     *       "sign_as": "Witness",
     *       "verification_method": "Whatsapp",
     *       "notification_methods": [
     *         "Whatsapp"
     *       ],
     *       "embedded": false,
     *       "step": 1
     *     }
     *   ]
     * }</pre>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "documents": 1,
     *     "credits": 1,
     *     "needs_extra_document": false,
     *     "extra_document_cost": 1,
     *     "total_credits": 1,
     *     "breakdown": [
     *       {
     *         "code": "NotificationWhatsapp",
     *         "name": "Whatsapp Notification",
     *         "cost": 0.9,
     *         "quantity": 2,
     *         "unit_cost": 0.45
     *       }
     *     ],
     *     "document_balance": 1,
     *     "credit_balance": 1,
     *     "has_sufficient_resources": false,
     *     "blocking_reason": null,
     *     "message": null
     *   }
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses: 200 Cost estimate; 400 The roles, signers or methods sent cannot
     * make a document (the same rules as creating it); 401 Missing or invalid credentials; 403 The
     * free workspace exceeds three signers (<code>FreePlanSignerLimit</code>), the plan lacks a
     * verification or notification method sent (<code>PlanRestricted</code>), or an OAuth app's
     * token lacks <code>documents:write</code> (<code>InsufficientScope</code>); also a deactivated
     * membership or a role; 404 The template is not in the workspace, or the workspace does not
     * exist; 500 Unexpected server error. {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the refusal code when the API
     * sends one. Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; 401/403
     * raise <code>AuthenticationException</code>, 429 raises <code>RateLimitException</code>, and
     * I/O failures raise <code>NetworkException</code>. Invalid local arguments raise
     * <code>ValidationException</code> before a request.</p>
     *
     * @param templateId template ID
     * @param request template signer estimate inputs
     * @param accountId explicit account ID, or {@code null} for the default
     * @return the cost breakdown
     * @throws ValidationException if no valid template signer roles are supplied or a delivery
     *         method is invalid
     */
    public Map<String, Object> estimateCostFromTemplate(String templateId, CreateDocumentFromTemplateRequest request, String accountId) {
        String tmplId = pathSegment(templateId, "Template ID");
        String accId = pathSegment(accountId(accountId), "Account ID");
        String json = serialise(templatePayload(request, true));
        return callMap("Failed to estimate cost from template",
                () -> http.post("/accounts/" + accId + "/templates/" + tmplId + "/documents/estimate-cost", json));
    }

    /**
     * Return a typed template-document cost estimate for an explicit or default account.
     *
     * <p>Wire contract, payloads and failures: {@link #estimateCostFromTemplate(String,
     * CreateDocumentFromTemplateRequest, String)}.
     * This method converts the same payload to the declared response model.</p>
     *
     * @param templateId template ID
     * @param request template signer estimate inputs
     * @param accountId explicit account ID, or {@code null} for the default
     * @return the typed cost breakdown
     * @throws ValidationException if no valid template signer roles are supplied or a delivery
     *         method is invalid
     */
    public CostEstimate estimateCostFromTemplateTyped(
            String templateId, CreateDocumentFromTemplateRequest request, String accountId) {
        return ResponseHandler.convert(
                estimateCostFromTemplate(templateId, request, accountId), CostEstimate.class);
    }

    /**
     * Verify a signed document by its signature hash ({@code GET /documents/{hash}/verify}). The
     * returned map carries {@code is_valid} plus, when valid, signing metadata. After
     * retention erasure the hash still verifies, with counts, dates and {@code erased_at}.
     *
     * <p><strong>HTTP:</strong> <code>GET /v1/documents/{documentSignatureHash}/verify</code>.
     * <strong>Authentication:</strong> Public (no SDK credential).</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>documentSignatureHash</code> (path, required): The document signature hash.</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "hash": "FE32EDDADE7CBDDCBB934E7402047450B0E59C02",
     *     "id": null,
     *     "agreement_code": null,
     *     "status": null,
     *     "page_count": null,
     *     "signer_count": null,
     *     "completed_count": null,
     *     "completed_at": null,
     *     "certificated_at": null,
     *     "erased_at": null,
     *     "verified_at": "2023-01-27T19:27:46Z",
     *     "is_valid": true,
     *     "message": ""
     *   }
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses: 200 Verification result; 500 Unexpected server error. Non-2xx
     * HTTP or numeric envelope statuses raise <code>ApiException</code>; 401/403 raise
     * <code>AuthenticationException</code>, 429 raises <code>RateLimitException</code>, and I/O
     * failures raise <code>NetworkException</code>. Invalid local arguments raise
     * <code>ValidationException</code> before a request.</p>
     *
     * @param hash document signature hash
     * @return raw verification result
     */
    public Map<String, Object> verify(String hash) {
        String h = pathSegment(hash, "Signature hash");
        return callMap("Failed to verify document", () -> http.get("/documents/" + h + "/verify"));
    }

    /**
     * Verify a signed document and return a typed result.
     *
     * <p>Wire contract, payloads and failures: {@link #verify(String)}.
     * This method converts the same payload to the declared response model.</p>
     *
     * @param hash document signature hash
     * @return typed verification result
     */
    public DocumentVerification verifyTyped(String hash) {
        return ResponseHandler.convert(verify(hash), DocumentVerification.class);
    }

    /**
     * Determine whether a document is certificated or every signer has completed.
     *
     * <p>Wire payloads and HTTP failures follow {@link #details(String)}.</p>
     *
     * @param documentId document ID
     * @return {@code true} when signing is complete
     */
    public boolean isFullySigned(String documentId) {
        Document details = this.details(documentId);
        if (CERTIFICATED.equals(details.getStatus())) return true;
        var summary = details.getAssignment() != null ? details.getAssignment().getSummary() : null;
        if (summary != null && summary.getSignerCount() != null) {
            return summary.getSignerCount() > 0 && summary.getSignerCount().equals(summary.getCompletedCount());
        }
        return false;
    }

    /**
     * Calculate signer completion counts and percentage from document details.
     *
     * <p>Wire payloads and HTTP failures follow {@link #details(String)}.</p>
     *
     * @param documentId document ID
     * @return signing progress
     */
    public SigningProgress getSigningProgress(String documentId) {
        Document details = this.details(documentId);
        var summary = details.getAssignment() != null ? details.getAssignment().getSummary() : null;
        int total = summary != null && summary.getSignerCount() != null ? summary.getSignerCount() : 0;
        int signed = summary != null && summary.getCompletedCount() != null ? summary.getCompletedCount() : 0;
        int pending = Math.max(total - signed, 0);
        double percentage = total > 0 ? Math.round((double) signed / total * 10_000.0) / 100.0 : 0.0;
        return new SigningProgress(signed, total, pending, percentage);
    }

    /**
     * List supported document statuses and whether each is deletable.
     *
     * <p><strong>HTTP:</strong> <code>GET /v1/documents/statuses</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": [
     *     {
     *       "code": "metadata_ready",
     *       "deletable": true
     *     }
     *   ]
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses: 200 Supported statuses; 401 Missing or invalid credentials; 500
     * Unexpected server error. Non-2xx HTTP or numeric envelope statuses raise
     * <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @return supported status definitions
     */
    public List<DocumentStatusInfo> getStatuses() {
        return callList("Failed to fetch document statuses",
                () -> http.get("/documents/statuses"),
                DocumentStatusInfo.class).getData();
    }

    /**
     * List the tags currently attached to a document.
     *
     * <p>{@code GET /accounts/{accountId}/documents/{documentId}/tags}.
     *
     * <p>Wire contract, payloads and failures: {@link #listTags(String, String)}.</p>
     *
     * @param documentId document ID
     * @return attached tags
     */
    public List<Tag> listTags(String documentId) {
        return listTags(documentId, null);
    }

    /**
     * List tags attached to a document in an explicit or default account.
     *
     * <p><strong>HTTP:</strong> <code>GET /v1/accounts/{accountId}/documents/{documentId}/tags</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>documentId</code> (path, required): The document ID.</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": [
     *     {
     *       "resource": "tag",
     *       "id": "fa8c09f3e709a8a1c82d69b1454",
     *       "name": "Contracts",
     *       "color": null,
     *       "created_at": "2026-05-14T12:00:00Z",
     *       "updated_at": "2026-05-14T12:00:00Z"
     *     }
     *   ]
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses: 200 Attached tags; 401 Missing or invalid credentials;
     * 404 Resource missing or outside team visibility; 500
     * Unexpected server error. Non-2xx HTTP or numeric envelope statuses raise
     * <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param documentId document ID
     * @param accountId explicit account ID, or {@code null} for the default
     * @return attached tags
     */
    public List<Tag> listTags(String documentId, String accountId) {
        return listTags(documentId, accountId, null);
    }

    /**
     * Lists a document's tags with usage counts. See {@link #listTags(String, String)} for the
     * response and failures. Pass {@code extra("expand", ...)} with any comma-separated
     * {@code in_use}, {@code documents_count}, {@code templates_count} and
     * {@code default_for_templates_count}. In a workspace with teams, the first two return 403
     * to a member who does not see every team.
     * @param documentId document ID
     * @param accountId explicit account ID, or null for the default
     * @param params query with {@code expand}, or null
     * @return attached tags, including the requested counts
     * @throws ValidationException if an ID is blank or a parameter is invalid
     */
    public List<Tag> listTags(String documentId, String accountId, ListParams params) {
        String accId = pathSegment(accountId(accountId), "Account ID");
        String docId = pathSegment(documentId, "Document ID");
        Map<String, Object> query = params != null ? params.toQueryParams() : Map.of();
        return callList("Failed to list document tags",
                () -> http.get("/accounts/" + accId + "/documents/" + docId + "/tags", query),
                Tag.class).getData();
    }

    /**
     * Replace the document's tag set using tag names. Unknown names are created by the API; an
     * empty list detaches all tags.
     *
     * <p>{@code PUT /accounts/{accountId}/documents/{documentId}/tags}.
     *
     * <p>Wire payloads and HTTP failures follow {@link #replaceTagIds(String, java.util.List, String)}.
     * Names must fit 64 Unicode characters after trimming and collapsing whitespace.</p>
     *
     * @param documentId document ID
     * @param tagNames replacement tag names; {@code null} detaches all tags
     * @return resulting attached-tag records; use their IDs when detaching
     */
    public List<Tag> replaceTags(String documentId, List<String> tagNames) {
        return replaceTags(documentId, tagNames, null);
    }

    /**
     * Replace document tags in an explicit or default account using tag names.
     *
     * <p>Wire payloads and HTTP failures follow {@link #replaceTagIds(String, java.util.List, String)}.
     * Names must fit 64 Unicode characters after trimming and collapsing whitespace.</p>
     *
     * @param documentId document ID
     * @param tagNames replacement tag names; {@code null} detaches all tags
     * @param accountId explicit account ID, or {@code null} for the default
     * @return resulting attached-tag records; use their IDs when detaching
     */
    public List<Tag> replaceTags(String documentId, List<String> tagNames, String accountId) {
        String accId = pathSegment(accountId(accountId), "Account ID");
        String docId = pathSegment(documentId, "Document ID");
        return sendDocumentTags(docId, tagNames != null ? tagNames : List.of(), accId, true);
    }

    /**
     * Replace the document's tag set using workspace tag IDs.
     *
     * <p>Wire contract, payloads and failures: {@link #replaceTagIds(String, List, String)}.</p>
     *
     * @param documentId document ID
     * @param tagIds replacement workspace tag IDs; {@code null} detaches all tags
     * @return resulting attached-tag records; use their IDs when detaching
     * @throws AssinafyException if an ID cannot be resolved before the document is changed
     */
    public List<Tag> replaceTagIds(String documentId, List<String> tagIds) {
        return replaceTagIds(documentId, tagIds, null);
    }

    /**
     * Replace document tags in an explicit or default account using workspace tag IDs.
     *
     * <p><strong>HTTP:</strong> <code>PUT /v1/accounts/{accountId}/documents/{documentId}/tags</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>documentId</code> (path, required): The document ID.</li>
     * </ul>
     * <p>Request body: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "tags": [
     *     "tags_example"
     *   ]
     * }</pre>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": [
     *     {
     *       "resource": "tag",
     *       "id": "fa8c09f3e709a8a1c82d69b1454",
     *       "name": "Contracts",
     *       "color": null,
     *       "created_at": "2026-05-14T12:00:00Z",
     *       "updated_at": "2026-05-14T12:00:00Z"
     *     }
     *   ]
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses: 200 Updated tags; 400 Invalid tag name or more than 1,000 names;
     * 401 Missing or invalid credentials;
     * 404 Resource missing or outside team visibility; 500
     * Unexpected server error. Non-2xx HTTP or numeric envelope statuses raise
     * <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param documentId document ID
     * @param tagIds replacement workspace tag IDs; {@code null} detaches all tags
     * @param accountId explicit account ID, or {@code null} for the default
     * @return resulting attached-tag records; use their IDs when detaching
     * @throws AssinafyException if an ID cannot be resolved before the document is changed
     */
    public List<Tag> replaceTagIds(String documentId, List<String> tagIds, String accountId) {
        String accId = pathSegment(accountId(accountId), "Account ID");
        String docId = pathSegment(documentId, "Document ID");
        return sendDocumentTags(docId, resolveTagIds(accId, tagIds), accId, true);
    }

    /**
     * Attach additional tags to a document using tag names without removing existing ones.
     * Unknown names are created by the API.
     *
     * <p>{@code POST /accounts/{accountId}/documents/{documentId}/tags}.
     *
     * <p>Wire payloads and HTTP failures follow {@link #appendTagIds(String, java.util.List, String)}.
     * Names must fit 64 Unicode characters after trimming and collapsing whitespace.</p>
     *
     * @param documentId document ID
     * @param tagNames tag names to attach; {@code null} sends an empty list
     * @return resulting attached-tag records; use their IDs when detaching
     */
    public List<Tag> appendTags(String documentId, List<String> tagNames) {
        return appendTags(documentId, tagNames, null);
    }

    /**
     * Append document tags in an explicit or default account using tag names.
     *
     * <p>Wire payloads and HTTP failures follow {@link #appendTagIds(String, java.util.List, String)}.
     * Names must fit 64 Unicode characters after trimming and collapsing whitespace.</p>
     *
     * @param documentId document ID
     * @param tagNames tag names to attach; {@code null} sends an empty list
     * @param accountId explicit account ID, or {@code null} for the default
     * @return resulting attached-tag records; use their IDs when detaching
     */
    public List<Tag> appendTags(String documentId, List<String> tagNames, String accountId) {
        String accId = pathSegment(accountId(accountId), "Account ID");
        String docId = pathSegment(documentId, "Document ID");
        return sendDocumentTags(docId, tagNames != null ? tagNames : List.of(), accId, false);
    }

    /**
     * Attach additional tags to a document using workspace tag IDs.
     *
     * <p>Wire contract, payloads and failures: {@link #appendTagIds(String, List, String)}.</p>
     *
     * @param documentId document ID
     * @param tagIds workspace tag IDs to attach; {@code null} sends an empty list
     * @return resulting attached-tag records; use their IDs when detaching
     * @throws AssinafyException if an ID cannot be resolved before the document is changed
     */
    public List<Tag> appendTagIds(String documentId, List<String> tagIds) {
        return appendTagIds(documentId, tagIds, null);
    }

    /**
     * Append document tags in an explicit or default account using workspace tag IDs.
     *
     * <p><strong>HTTP:</strong> <code>POST /v1/accounts/{accountId}/documents/{documentId}/tags</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>documentId</code> (path, required): The document ID.</li>
     * </ul>
     * <p>Request body: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "tags": [
     *     "tags_example"
     *   ]
     * }</pre>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": [
     *     {
     *       "resource": "tag",
     *       "id": "fa8c09f3e709a8a1c82d69b1454",
     *       "name": "Contracts",
     *       "color": null,
     *       "created_at": "2026-05-14T12:00:00Z",
     *       "updated_at": "2026-05-14T12:00:00Z"
     *     }
     *   ]
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses: 200 Attached tags; 400 Invalid tag name or more than 1,000 names;
     * 401 Missing or invalid credentials;
     * 404 Resource missing or outside team visibility; 500
     * Unexpected server error. Non-2xx HTTP or numeric envelope statuses raise
     * <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param documentId document ID
     * @param tagIds workspace tag IDs to attach; {@code null} sends an empty list
     * @param accountId explicit account ID, or {@code null} for the default
     * @return resulting attached-tag records; use their IDs when detaching
     * @throws AssinafyException if an ID cannot be resolved before the document is changed
     */
    public List<Tag> appendTagIds(String documentId, List<String> tagIds, String accountId) {
        String accId = pathSegment(accountId(accountId), "Account ID");
        String docId = pathSegment(documentId, "Document ID");
        return sendDocumentTags(docId, resolveTagIds(accId, tagIds), accId, false);
    }

    private List<String> resolveTagIds(String accountId, List<String> tagIds) {
        List<String> requested = tagIds != null ? tagIds : List.of();
        if (requested.isEmpty()) return requested;
        Map<String, String> namesById = workspaceTagNames(accountId, requested);
        if (!namesById.keySet().containsAll(requested)) {
            throw new AssinafyException("Unable to resolve one or more workspace tag IDs");
        }
        return requested.stream().map(namesById::get).toList();
    }

    private List<Tag> sendDocumentTags(
            String documentId, List<String> tags, String accountId, boolean replace) {
        String path = "/accounts/" + accountId + "/documents/" + documentId + "/tags";
        TagResource.validateNames(tags);
        String json = serialise(Map.of("tags", tags));
        String label = replace ? "Failed to replace document tags" : "Failed to append document tags";
        return callList(label, () -> replace ? http.put(path, json) : http.post(path, json),
                Tag.class).getData();
    }

    private Map<String, String> workspaceTagNames(String accountId, List<String> tagIds) {
        Map<String, String> names = new HashMap<>();
        int page = 1;
        int lastPage;
        do {
            int currentPage = page;
            PaginatedResult<Tag> result = callList("Failed to resolve workspace tags",
                    () -> http.get("/accounts/" + accountId + "/tags",
                            Map.of("page", currentPage, "per-page", 50)), Tag.class);
            result.getData().stream()
                    .filter(tag -> tagIds.contains(tag.getId()))
                    .forEach(tag -> names.put(tag.getId(), tag.getName()));
            lastPage = result.getMeta() != null && result.getMeta().getLastPage() != null
                    ? result.getMeta().getLastPage() : currentPage;
            page++;
        } while (page <= lastPage && names.size() < tagIds.size());
        return names;
    }

    /**
     * Detach a single tag from a document (the tag itself is not deleted).
     *
     * <p>{@code DELETE /accounts/{accountId}/documents/{documentId}/tags/{tagId}}.
     *
     * <p>Wire contract, payloads and failures: {@link #detachTag(String, String, String)}.</p>
     *
     * @param documentId document ID
     * @param tagId attached-tag ID returned by {@link #listTags(String)} or the attach response
     */
    public void detachTag(String documentId, String tagId) {
        detachTag(documentId, tagId, null);
    }

    /**
     * Detach a tag from a document in an explicit or default account.
     *
     * <p><strong>HTTP:</strong> <code>DELETE /v1/accounts/{accountId}/documents/{documentId}/tags/{tagId}</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>documentId</code> (path, required): The document ID.</li>
     * <li><code>tagId</code> (path, required): The tag ID.</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "detached": true
     *   }
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses: 200 Tag detached; 401 Missing or invalid credentials;
     * 404 Resource missing or outside team visibility; 500
     * Unexpected server error. Non-2xx HTTP or numeric envelope statuses raise
     * <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param documentId document ID
     * @param tagId attached-tag ID returned by a list or attach operation
     * @param accountId explicit account ID, or {@code null} for the default
     */
    public void detachTag(String documentId, String tagId, String accountId) {
        String accId = pathSegment(accountId(accountId), "Account ID");
        String docId = pathSegment(documentId, "Document ID");
        String tid = pathSegment(tagId, "Tag ID");
        callVoid("Failed to detach document tag",
                () -> http.delete("/accounts/" + accId + "/documents/" + docId + "/tags/" + tid));
    }

    private void validateUpload(byte[] fileData, String fileName) {
        if (fileData == null || fileData.length == 0) {
            throw new ValidationException("File data is empty", Map.of("fileName", fileName != null ? fileName : ""));
        }
        if (fileName == null || fileName.lastIndexOf('.') < 0 || !Set.of("pdf", "doc", "docx", "odt")
                .contains(fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT))) {
            throw new ValidationException("Only PDF, DOC, DOCX and ODT files are supported", Map.of("fileName", fileName != null ? fileName : ""));
        }
        if (fileData.length > MAX_UPLOAD_BYTES) {
            throw new ValidationException("File size exceeds maximum allowed (25MB)",
                    Map.of("fileSize", fileData.length, "maxSize", MAX_UPLOAD_BYTES));
        }
    }

    private Map<String, Object> templatePayload(CreateDocumentFromTemplateRequest request, boolean estimate) {
        if (request == null || request.getSigners() == null || request.getSigners().isEmpty()) {
            throw new ValidationException("At least one template signer is required");
        }
        List<Map<String, Object>> signers = request.getSigners().stream()
                .map(signer -> templateSignerPayload(signer, estimate))
                .toList();
        Map<String, Object> body = new HashMap<>();
        body.put("signers", signers);
        if (request.getRequireSignatureImage() != null) {
            body.put("require_signature_image", request.getRequireSignatureImage());
        }
        // Only the API knows which roles are copy receivers, whose verification method it ignores.
        SigningRules.putHiddenSigners(body, request.getHideSigners(), request.getHideSignerCount(), Stream.empty());
        if (!estimate) {
            requireExpiration(request.getExpiresAt());
            SigningRules.validateCreditCeiling(request.getMaxTotalCredits());
            if (request.getMaxTotalCredits() != null) body.put("max_total_credits", request.getMaxTotalCredits());
            if (request.getName() != null) body.put("name", request.getName());
            if (request.getMessage() != null) body.put("message", request.getMessage());
            if (request.getExpiresAt() != null) body.put("expires_at", request.getExpiresAt());
            if (request.getEditorFields() != null) {
                for (Object field : request.getEditorFields()) {
                    boolean scalar = field == null || field instanceof CharSequence || field instanceof Number
                            || field instanceof Boolean;
                    if (scalar || field instanceof Map<?, ?> entry && (!(entry.get("field_id") instanceof String)
                            || !(entry.get("value") instanceof Object value) || value.equals("")
                            || !(value instanceof String || value instanceof Number || value.equals(true)))) {
                        throw new ValidationException(
                                "Each editor field requires a string field_id and a value: nonempty text, a number or true");
                    }
                }
                body.put("editor_fields", request.getEditorFields());
            }
            if (request.getTags() != null) {
                TagResource.validateNames(request.getTags());
                body.put("tags", request.getTags());
            }
            if (request.getTeamId() != null) body.put("team_id", requireId(request.getTeamId(), "Team ID"));
        }
        return body;
    }

    private Map<String, Object> templateSignerPayload(TemplateSigner signer, boolean estimate) {
        if (signer == null || signer.getRoleId() == null || signer.getRoleId().isBlank()) {
            throw new ValidationException("Every template signer requires a role ID");
        }
        SigningRules.validateDeliveryMethods(signer.getVerificationMethod(), signer.getNotificationMethods());
        Map<String, Object> value = new HashMap<>();
        value.put("role_id", signer.getRoleId());
        SigningRules.validateCapacity(signer.getSignAs());
        if (signer.getSignAs() != null) value.put("sign_as", signer.getSignAs());
        SigningRules.validateEmbedded(signer.getEmbedded(), signer.getVerificationMethod());
        if (signer.getEmbedded() != null) value.put("embedded", signer.getEmbedded());
        if (!estimate) {
            if (signer.getId() != null && !signer.getId().isBlank()) {
                value.put("id", signer.getId());
            } else {
                requireEmail(signer.getEmail());
                value.put("email", signer.getEmail());
                if (signer.getName() != null) {
                    requireText(signer.getName(), "Template signer name", 255);
                    value.put("name", signer.getName());
                }
                if (signer.getWhatsappPhoneNumber() != null) {
                    requireWhatsappPhoneNumber(signer.getWhatsappPhoneNumber());
                    value.put("whatsapp_phone_number", signer.getWhatsappPhoneNumber());
                }
            }
        }
        if (signer.getVerificationMethod() != null) {
            value.put("verification_method", signer.getVerificationMethod());
        }
        if (signer.getNotificationMethods() != null) {
            value.put("notification_methods", signer.getNotificationMethods());
        }
        if (signer.getStep() != null) {
            if (signer.getStep() < 1) throw new ValidationException("Template signer step must be positive");
            value.put("step", signer.getStep());
        }
        return value;
    }

    private static void sleep(long nanos) {
        try {
            TimeUnit.NANOSECONDS.sleep(nanos);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new NetworkException("Interrupted while waiting for document readiness", e);
        }
    }
    /**
     * Download a document thumbnail, optionally rendered from the certificated artifact.
     *
     * <p>Download the thumbnail image of a document's first page.</p>
     * <p>With <code>certificated</code> the SDK sends <code>artifact=certificated</code>; otherwise
     * this is {@link #thumbnail(String)}.</p>
     *
     * <p><strong>HTTP:</strong> <code>GET /v1/documents/{documentId}/thumbnail</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code> or
     * <code>signerAccessCode</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>documentId</code> (path, required): Document ID.</li>
     * <li><code>artifact</code> (query, optional): <code>certificated</code>: the page, or the
     * thumbnail, as it is in the signed document, with its signatures and stamps. Only for a
     * certificated document, and only for the workspace's members and apps: <code>404</code> when
     * the document isn't certificated or the caller uses a signer's access code. The first request
     * for a page renders it with the pages around it, ten at a time, so it takes longer than the
     * next ones; a request that finds the document's pages being rendered waits up to 30 seconds,
     * then answers <code>503</code> with <code>Retry-After</code> if they still aren't ready; it
     * answers <code>503</code> at once when the API is already rendering as many pages as it
     * allows. Sent with <code>Cache-Control: no-store</code>. The certificate pages at the end of
     * the signed file have no page ID and no render, and the visible seal of a document signed with
     * a digital certificate is only in its <code>pades</code> file. Any other value is
     * ignored.</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>image/*</code>, raw bytes.</p>
     * <p>Documented HTTP statuses: 200 The thumbnail image; 304 Not modified: the
     * <code>If-None-Match</code> or <code>If-Modified-Since</code> sent matches the page. No body;
     * 400 With a signer access code: the signer's step has not started yet (sequential signing);
     * 401 Missing or invalid credentials; 403 Authenticated but not allowed to perform this action;
     * 404 The requested resource does not exist; 410 With a signer access code: the code is closed,
     * because its signer finished (for a document of an envelope, every document of it they are on)
     * more than 30 minutes ago. It still shows the signer's status and asks for the certified copy
     * (<code>GET /v1/sign</code>); 500 Unexpected server error; 503 With
     * <code>artifact=certificated</code>: another request was still rendering the page after 30
     * seconds, or the API was already rendering as many pages as it allows at once. Try again after
     * the <code>Retry-After</code> seconds. Non-2xx HTTP or numeric envelope statuses raise
     * <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param documentId document ID
     * @param certificated true to render the signed artifact; workspace credentials required
     * @return thumbnail bytes
     * @throws ValidationException if local arguments are invalid
     */
    public byte[] thumbnail(String documentId, boolean certificated) {
        if (!certificated) return thumbnail(documentId);
        String path = "/documents/" + pathSegment(documentId, "Document ID") + "/thumbnail?artifact=certificated";
        return callBinary("Failed to download signed thumbnail", () -> http.getBinary(path));
    }

    /**
     * Download one rendered document page, optionally from the certificated artifact.
     *
     * <p>Download the rendered image of a specific document page.</p>
     * <p>With <code>certificated</code> the SDK sends <code>artifact=certificated</code>; otherwise
     * this is {@link #downloadPage(String, String)}.</p>
     *
     * <p><strong>HTTP:</strong> <code>GET
     * /v1/documents/{documentId}/pages/{pageId}/download</code>. <strong>Authentication:</strong>
     * Bearer token or <code>X-Api-Key</code> or <code>signerAccessCode</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>documentId</code> (path, required): Document ID.</li>
     * <li><code>pageId</code> (path, required): The page ID.</li>
     * <li><code>artifact</code> (query, optional): <code>certificated</code>: the page, or the
     * thumbnail, as it is in the signed document, with its signatures and stamps. Only for a
     * certificated document, and only for the workspace's members and apps: <code>404</code> when
     * the document isn't certificated or the caller uses a signer's access code. The first request
     * for a page renders it with the pages around it, ten at a time, so it takes longer than the
     * next ones; a request that finds the document's pages being rendered waits up to 30 seconds,
     * then answers <code>503</code> with <code>Retry-After</code> if they still aren't ready; it
     * answers <code>503</code> at once when the API is already rendering as many pages as it
     * allows. Sent with <code>Cache-Control: no-store</code>. The certificate pages at the end of
     * the signed file have no page ID and no render, and the visible seal of a document signed with
     * a digital certificate is only in its <code>pades</code> file. Any other value is
     * ignored.</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>image/*</code>, raw bytes.</p>
     * <p>Documented HTTP statuses: 200 The page image; 304 Not modified: the
     * <code>If-None-Match</code> or <code>If-Modified-Since</code> sent matches the page. No body;
     * 400 With a signer access code: the signer's step has not started yet (sequential signing);
     * 401 Missing or invalid credentials; 403 Authenticated but not allowed to perform this action;
     * 404 The requested resource does not exist; 410 With a signer access code: the code is closed,
     * because its signer finished (for a document of an envelope, every document of it they are on)
     * more than 30 minutes ago. It still shows the signer's status and asks for the certified copy
     * (<code>GET /v1/sign</code>); 500 Unexpected server error; 503 With
     * <code>artifact=certificated</code>: another request was still rendering the page after 30
     * seconds, or the API was already rendering as many pages as it allows at once. Try again after
     * the <code>Retry-After</code> seconds. Non-2xx HTTP or numeric envelope statuses raise
     * <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param documentId document ID
     * @param pageId document page ID
     * @param certificated true to render the signed artifact; respect 503 Retry-After while
     *     rendering
     * @return rendered page bytes
     * @throws ValidationException if local arguments are invalid
     */
    public byte[] downloadPage(String documentId, String pageId, boolean certificated) {
        if (!certificated) return downloadPage(documentId, pageId);
        String path = "/documents/" + pathSegment(documentId, "Document ID") + "/pages/"
                + pathSegment(pageId, "Page ID") + "/download?artifact=certificated";
        return callBinary("Failed to download signed page", () -> http.getBinary(path));
    }

    /**
     * List a document's watchers.
     *
     * <p>The contacts set with <strong>Set a document's watchers</strong>, in the order they were
     * set. A deleted contact is left out.</p>
     *
     * <p><strong>HTTP:</strong> <code>GET /v1/documents/{documentId}/watchers</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>documentId</code> (path, required): Document ID.</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented
     * fields; optional fields may be absent or null. The SDK returns the <code>data</code>
     * value.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": [
     *     {
     *       "resource": "signer",
     *       "id": "62d6ee35c7741ca4006b9e11",
     *       "full_name": "John Signer",
     *       "email": "john&#64;example.invalid",
     *       "whatsapp_phone_number": "+15555550123",
     *       "government_id": "39053344705",
     *       "has_accepted_terms": false
     *     }
     *   ]
     * }</pre>
     * <p>Documented HTTP statuses: 200 The document's watchers; 401 Missing or invalid credentials;
     * 403 Authenticated but not allowed to perform this action; 404 The document is not in the
     * workspace; 500 Unexpected server error. Non-2xx HTTP or numeric envelope statuses raise
     * <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param documentId document ID
     * @return the document's watchers, in the order they were set
     * @throws ValidationException if local arguments are invalid
     */
    public List<Signer> listWatchers(String documentId) {
        String path = "/documents/" + pathSegment(documentId, "Document ID") + "/watchers";
        return callList("Failed to list watchers", () -> http.get(path), Signer.class).getData();
    }
    /**
     * Set a document's watchers.
     *
     * <p>Replaces the document's watchers: up to 10 contacts of the workspace, each with an e-mail
     * address, who follow the document without signing it. Each is e-mailed once the document ends:
     * declined (naming who declined), expired or signed by all. The e-mail names the document and
     * its sender, and nothing else of it: no link, no file. It is queued, so it goes out shortly
     * after. Naming a contact here is what lets them receive it; the workspace's notification
     * settings don't apply to them. A signer named as a watcher gets this e-mail besides their own.
     * They can be set before the document is sent and changed until it ends; an empty list removes
     * them all.</p>
     *
     * <p><strong>HTTP:</strong> <code>PUT /v1/documents/{documentId}/watchers</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>documentId</code> (path, required): Document ID.</li>
     * </ul>
     * <p>Request body: <code>application/json</code>. Illustrative payload with the documented
     * fields; optional fields may be absent or null.</p>
     * <pre>{
     *   "watcher_ids": [
     *     "62d6ee35c7741ca4006b9e11"
     *   ]
     * }</pre>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented
     * fields; optional fields may be absent or null. The SDK returns the <code>data</code>
     * value.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": [
     *     {
     *       "resource": "signer",
     *       "id": "62d6ee35c7741ca4006b9e11",
     *       "full_name": "John Signer",
     *       "email": "john&#64;example.invalid",
     *       "whatsapp_phone_number": "+15555550123",
     *       "government_id": "39053344705",
     *       "has_accepted_terms": false
     *     }
     *   ]
     * }</pre>
     * <p>Documented HTTP statuses: 200 The document's watchers; 400 <code>watcher_ids</code>
     * missing or not a list of ids; more than 10; an id that is not a contact of the workspace or a
     * contact without an e-mail address; or the document has ended (expired, signed by all,
     * declined, cancelled or failed); 401 Missing or invalid credentials; 403 Authenticated but not
     * allowed to perform this action; 404 The document is not in the workspace; 500 Unexpected
     * server error. Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>;
     * 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param documentId document ID
     * @param watcherIds up to ten distinct contact IDs; empty clears all watchers
     * @return the document's watchers after the replacement
     * @throws ValidationException if local arguments are invalid
     */
    public List<Signer> setWatchers(String documentId, List<String> watcherIds) {
        String path = "/documents/" + pathSegment(documentId, "Document ID") + "/watchers";
        if (watcherIds == null) throw new ValidationException("Watcher IDs are required");
        Set<String> unique = new LinkedHashSet<>();
        for (String id : watcherIds) unique.add(requireId(id, "Watcher ID"));
        if (unique.size() > 10) throw new ValidationException("A document takes at most 10 watchers");
        String json = serialise(Map.of("watcher_ids", unique));
        return callList("Failed to set watchers", () -> http.put(path, json), Signer.class).getData();
    }

}
