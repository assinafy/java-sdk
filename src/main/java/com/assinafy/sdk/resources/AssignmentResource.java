package com.assinafy.sdk.resources;

import com.assinafy.sdk.Logger;
import com.assinafy.sdk.models.SignerNotificationHistory;
import com.assinafy.sdk.models.SignerCapacity;
import com.assinafy.sdk.models.SignerReplacementPreview;
import com.assinafy.sdk.exceptions.AssinafyException;
import com.assinafy.sdk.exceptions.ValidationException;
import com.assinafy.sdk.http.ApiHttpClient;
import com.assinafy.sdk.models.Assignment;
import com.assinafy.sdk.models.CostEstimate;
import com.assinafy.sdk.models.Document;
import com.assinafy.sdk.models.PaginatedResult;
import com.assinafy.sdk.models.SignerIdentityReview;
import com.assinafy.sdk.models.ResendNotificationResponse;
import com.assinafy.sdk.models.ResendCostEstimate;
import com.assinafy.sdk.models.WhatsappNotification;
import com.assinafy.sdk.models.enums.AssignmentMethod;
import com.assinafy.sdk.request.CreateAssignmentRequest;
import com.assinafy.sdk.request.ListParams;
import com.assinafy.sdk.request.SignerReference;
import com.assinafy.sdk.util.ResponseHandler;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Assignment creation, cost estimation, notification, and signer-facing operations. */
public class AssignmentResource extends BaseResource {

    /** Stable validation code returned when a certificate signer is not known to be virtual. */
    public static final String DIGITAL_CERTIFICATE_REQUIRES_VIRTUAL_METHOD =
            SigningRules.DIGITAL_CERTIFICATE_REQUIRES_VIRTUAL_METHOD;

    private static final String VIRTUAL = AssignmentMethod.VIRTUAL.getValue();
    private static final String COLLECT = AssignmentMethod.COLLECT.getValue();

    /**
     * Create assignment operations with a default account and logger.
     *
     * @param http HTTP transport
     * @param defaultAccountId optional default account ID
     * @param logger diagnostic logger
     */
    public AssignmentResource(ApiHttpClient http, String defaultAccountId, Logger logger) {
        super(http, defaultAccountId, logger);
    }

    /**
     * Create assignment operations with a default account and no-op logging.
     *
     * @param http HTTP transport
     * @param defaultAccountId optional default account ID
     */
    public AssignmentResource(ApiHttpClient http, String defaultAccountId) {
        super(http, defaultAccountId);
    }

    /**
     * Create account-independent assignment operations with no-op logging.
     *
     * @param http HTTP transport
     */
    public AssignmentResource(ApiHttpClient http) {
        super(http);
    }

    /**
     * List the assignments belonging to the authenticated user's <em>current account</em>
     * ({@code GET /v1/assignments}), paginated via {@code page}/{@code per-page}.
     *
     * <p>This overload supplies the client's default {@code accountId} query automatically when one
     * is configured; bearer sessions may resolve their account without it.
     *
     * <p>Wire contract, payloads and failures: {@link #list(ListParams, String)}.</p>
     *
     * @param params paging and filtering parameters, or {@code null}
     * @return matching assignments and pagination metadata
     */
    public PaginatedResult<Assignment> list(ListParams params) {
        return list(params, null);
    }

    /**
     * List assignments, adding {@code accountId} query context when an explicit or default account
     * is available.
     *
     * <p><strong>HTTP:</strong> <code>GET /v1/assignments</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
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
     *       "resource": "assignment",
     *       "id": "615606ef81d199996981dbce",
     *       "document_id": "615601fab04c0a3147bb1246",
     *       "created_at": "2026-06-03T03:54:16Z",
     *       "sender_email": "sender@example.invalid",
     *       "method": "virtual",
     *       "expires_at": null,
     *       "message": null,
     *       "signers": [
     *         {
     *           "resource": "signer",
     *           "id": "62d6ee35c7741ca4006b9e11",
     *           "full_name": "John Signer",
     *           "email": null,
     *           "whatsapp_phone_number": null,
     *           "has_accepted_terms": false,
     *           "verification_method": null,
     *           "notification_methods": null,
     *           "step": null,
     *           "notified": null,
     *           "completed": null,
     *           "notification_history": null
     *         }
     *       ],
     *       "copy_receivers": [
     *         {}
     *       ],
     *       "items": [
     *         {
     *           "id": "id_example",
     *           "page": null,
     *           "signer": {},
     *           "field": null,
     *           "display_settings": null,
     *           "value": null,
     *           "completed": false
     *         }
     *       ],
     *       "summary": {
     *         "signer_count": 1,
     *         "completed_count": 0,
     *         "signers": [
     *           {}
     *         ]
     *       },
     *       "signing_urls": [
     *         {
     *           "signer_id": "signer_id_example",
     *           "url": "https://api.assinafy.com.br/v1/sign/doc1?email=joe@example.invalid"
     *         }
     *       ]
     *     }
     *   ]
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses: 200 A page of assignments; 400 Neither <code>accountId</code>
     * nor an OAuth token names the workspace; 401 Missing or invalid credentials; 403 Authenticated
     * but not allowed to perform this action; 404 The workspace does not exist; 500 Unexpected
     * server error. Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>;
     * 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param params paging and filtering parameters, or {@code null}
     * @param accountId explicit account ID, or {@code null} to use the default/session context
     * @return matching assignments and pagination metadata
     */
    public PaginatedResult<Assignment> list(ListParams params, String accountId) {
        Map<String, Object> queryParams = new HashMap<>(params != null ? params.toQueryParams() : Map.of());
        String id = accountId != null ? requireId(accountId, "Account ID") : defaultAccountId;
        if (id != null && !id.isBlank()) queryParams.put("accountId", id);
        return callList("Failed to list assignments", () -> http.get("/assignments", queryParams), Assignment.class);
    }

    /**
     * List assignments with default paging and account context.
     *
     * <p>Wire contract, payloads and failures: {@link #list(ListParams, String)}.</p>
     *
     * @return matching assignments and pagination metadata
     */
    public PaginatedResult<Assignment> list() {
        return list(new ListParams());
    }

    /**
     * Request signatures for a document ({@code POST /documents/{documentId}/assignments}). The
     * request {@code method} defaults to {@code virtual}, which needs at least one signer.
     * With {@code collect}, the API infers signers from placed fields. Each explicit
     * {@link SignerReference} needs an ID and must own a field in that mode. Verification methods are
     * {@code Email}, {@code Whatsapp}, {@code DigitalCertificate}, {@code IdDocumentFaceMatchBasic}
     * or {@code Bypass} (needs the {@code VerificationBypass} signing feature); notification methods, when
     * supplied, may be empty, but every element must be {@code Email} or {@code Whatsapp} ({@code Bypass} is also accepted
     * for a Bypass signer). If one
     * signer supplies a step, all must do so and the positive steps must be contiguous from 1. A
     * digital-certificate signer must be alone in its step and requires {@code method: virtual};
     * {@code collect} requires nonempty entries. Returns the created {@link Assignment} (signers,
     * items, summary and per-signer signing URLs).
     * A contact may appear twice under the same exact ID with distinct explicit {@code sign_as}
     * values and identical delivery, step and embedding settings. Each collect field for them
     * needs one of those capacities and both must appear. They sign and are priced once.
     * {@code require_scroll_to_end} requires a scroll declaration when signing.
     * On paid plans, {@code hide_signers: true} hides the signers from each other in messages,
     * signer responses and certified copies. {@code hide_signer_count: true} also hides how many
     * there are and needs {@code hide_signers: true}. Neither accepts a {@code DigitalCertificate}
     * signer. The sender, approvers and copy receivers still see everything.
     * A placed field may carry {@code field_name} (up to 255 characters) and
     * {@code field_required} to rename it or change whether it is required on this document only.
     * Signature, initial and signing-date fields ignore both.
     * With {@code require_signature_image: true}, virtual signers need an existing or new
     * signature image before signing. Collect already requires one. Certificate signers are exempt.
     * On paid plans, distinct {@code approvers} verify by Email (default) or Whatsapp and all
     * must approve before signers receive invitations. A rejection stops the document.
     * {@code signing_urls} initially covers the reviewers. {@code allow_handoff} defaults to
     * false and permits one transfer by an eligible signer when true.
     * The default transport submits the assignment once. After an uncertain result,
     * read the document before trying again. To recover by key, use
     * {@link #create(String, CreateAssignmentRequest, String)} from the first attempt.
     *
     * <p><strong>HTTP:</strong> <code>POST /v1/documents/{documentId}/assignments</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>documentId</code> (path, required): Document ID.</li>
     * </ul>
     * <p>Request body: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "method": "collect",
     *   "approvers": [{"id": "reviewer-id", "verification_method": "Email"}],
     *   "allow_handoff": true,
     *   "signers": [
     *     {
     *       "id": "615605f50e968054a5b7c9b8",
     *       "verification_method": "Email",
     *       "notification_methods": [
     *         "Email"
     *       ],
     *       "step": 1
     *     }
     *   ],
     *   "entries": [
     *     {
     *       "page_id": "page_id_example",
     *       "fields": [
     *         {
     *           "signer_id": "615605f50e968054a5b7c9b8",
     *           "field_id": "field_id_example",
     *           "field_name": "Job title",
     *           "field_required": false,
     *           "display_settings": {
     *             "left": 69,
     *             "top": 282,
     *             "width": 421,
     *             "height": 45.86,
     *             "fontFamily": "Arial",
     *             "fontSize": 22,
     *             "backgroundColor": "#D5EBFF"
     *           }
     *         }
     *       ]
     *     }
     *   ],
     *   "message": "",
     *   "expires_at": "2030-10-05T12:00:00Z",
     *   "copy_receiver_ids": [
     *     "copy_signer_id"
     *   ],
     *   "require_scroll_to_end": true,
     *   "require_signature_image": true,
     *   "hide_signers": true,
     *   "hide_signer_count": false,
     *   "reminder": "weekly",
     *   "max_total_credits": 1.5
     * }</pre>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "resource": "assignment",
     *     "id": "615606ef81d199996981dbce",
     *     "document_id": "615601fab04c0a3147bb1246",
     *     "created_at": "2026-06-03T03:54:16Z",
     *     "sender_email": "sender@example.invalid",
     *     "method": "virtual",
     *     "expires_at": null,
     *     "message": null,
     *     "signers": [
     *       {
     *         "resource": "signer",
     *         "id": "62d6ee35c7741ca4006b9e11",
     *         "full_name": "John Signer",
     *         "email": null,
     *         "whatsapp_phone_number": null,
     *         "has_accepted_terms": false,
     *         "verification_method": null,
     *         "notification_methods": null,
     *         "step": null,
     *         "notified": null,
     *         "completed": null,
     *         "notification_history": null
     *       }
     *     ],
     *     "copy_receivers": [
     *       {}
     *     ],
     *     "items": [
     *       {
     *         "id": "id_example",
     *         "page": null,
     *         "signer": {},
     *         "field": null,
     *         "display_settings": null,
     *         "value": null,
     *         "completed": false
     *       }
     *     ],
     *     "summary": {
     *       "signer_count": 1,
     *       "completed_count": 0,
     *       "signers": [
     *         {}
     *       ]
     *     },
     *     "signing_urls": [
     *       {
     *         "signer_id": "signer_id_example",
     *         "url": "https://api.assinafy.com.br/v1/sign/doc1?email=joe@example.invalid"
     *       }
     *     ]
     *   }
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses: 200 The created assignment; 400 The request was rejected because
     * of its current state or invalid input; 401 Missing or invalid credentials; 403 The free
     * workspace exceeds three signers (<code>FreePlanSignerLimit</code>), the plan lacks a
     * verification or notification method or automatic reminders are unavailable
     * (<code>PlanRestricted</code>), or an OAuth app's
     * token lacks <code>documents:write</code> (<code>InsufficientScope</code>); also a deactivated
     * membership or a role; 404 The document is not in the workspace; 409 The request sent
     * <code>max_total_credits</code> and costs more now (<code>CreditCeilingExceeded</code>):
     * estimate again and decide. Nothing was created or charged; 429 A free workspace's daily
     * signer e-mail limit is used up (<code>FreePlanEmailLimit</code>), even when the request sends
     * no notification; the <code>Retry-After</code> header gives the seconds to wait and nothing is
     * created or charged; 503 the daily email limit could not be checked and nothing was created
     * or charged; 500 Unexpected server error. {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the refusal code when the API
     * sends one. Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; 401/403
     * raise <code>AuthenticationException</code>, 429 raises <code>RateLimitException</code>, and
     * I/O failures raise <code>NetworkException</code>. Invalid local arguments raise
     * <code>ValidationException</code> before a request.</p>
     *
     * <p>Each signer also accepts optional {@code sign_as}, for example
     * {@code "Witness"}; omission defaults to {@code "Sign"}. The capacity appears on the
     * certificate page. See {@link SignerReference#getSignAs()} and {@link #signerCapacities(String)}.</p>
     *
     * @param documentId document receiving the assignment
     * @param request assignment method, signers, entries, delivery settings, reminders and scroll requirement
     * @return the created assignment
     * @throws ValidationException if the request, method, signer references, delivery methods,
     *         signing order, certificate/method combination, or collect entries are invalid;
     *         certificate/method errors use
     *         {@link #DIGITAL_CERTIFICATE_REQUIRES_VIRTUAL_METHOD} in {@code getErrors().get("code")}
     */
    public Assignment create(String documentId, CreateAssignmentRequest request) {
        return create(documentId, request, null);
    }

    /**
     * Creates an assignment with an optional {@code Idempotency-Key} header on
     * {@code POST /v1/documents/{documentId}/assignments}. See
     * {@link #create(String, CreateAssignmentRequest)} for the JSON body, response and errors.
     * A key belongs to one document and never expires. Reusing it returns the current assignment
     * regardless of body changes, without charging or inviting again. OAuth needs both
     * {@code documents:write} and {@code documents:read} for this behavior. Without read access
     * the API ignores the key. On 409 {@code IdempotencyKeyInUse}, retry later with the same key.
     *
     * @param documentId document receiving the assignment
     * @param request assignment settings and participants
     * @param idempotencyKey new case-sensitive printable ASCII key, or null to omit
     * @return the created assignment or its current state on a repeat request
     * @throws ValidationException for invalid input or a blank or nonprintable key
     */
    public Assignment create(String documentId, CreateAssignmentRequest request, String idempotencyKey) {
        String docId = pathSegment(documentId, "Document ID");
        SigningRules.validateIdempotencyKey(idempotencyKey);
        Map<String, Object> body = buildAssignmentPayload(request, false);
        logInfo("Creating assignment", Map.of("documentId", docId));
        String json = serialise(body);
        Assignment assignment = call("Failed to create assignment",
                () -> http.post("/documents/" + docId + "/assignments", json, idempotencyKey), Assignment.class);
        if (assignment == null || assignment.getId() == null || assignment.getId().isBlank()) {
            throw new AssinafyException("Assignment creation succeeded but no assignment ID was returned");
        }
        return assignment;
    }

    /**
     * Estimate the credit cost of requesting signatures, without creating the assignment
     * ({@code POST /documents/{documentId}/assignments/estimate-cost}). Unlike creation, the
     * estimate includes reviewer invitations. Send the same {@code approvers} (with at least
     * one signer ID) and {@code allow_handoff} as on creation, plus {@code method}, {@code signers} and
     * {@code entries}; optional signer IDs, steps and embedded flags are preserved, and unset
     * fields are omitted. Every estimate requires at least one signer, because the API prices per
     * signer in both modes. Entries are optional, and steps may be mixed or have gaps, but a
     * digital-certificate signer still needs its own step. {@code hide_signers} and
     * {@code hide_signer_count} are checked as on creation and add no cost. For one contact in two
     * capacities, supply a field for each capacity with matching {@code sign_as} and a text or
     * numeric {@code signer_id}. Returns a
     * cost breakdown map ({@code credits},
     * {@code total_credits},
     * {@code document_balance}, {@code has_sufficient_resources}, …).
     *
     * <p><strong>HTTP:</strong> <code>POST /v1/documents/{documentId}/assignments/estimate-cost</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>documentId</code> (path, required): Document ID.</li>
     * </ul>
     * <p>Request body: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "method": "virtual",
     *   "approvers": [{"id": "reviewer-id", "verification_method": "Email"}],
     *   "allow_handoff": true,
     *   "signers": [
     *     {
     *       "id": "signer-id",
     *       "sign_as": "Witness",
     *       "embedded": false,
     *       "step": 1,
     *       "verification_method": "Whatsapp",
     *       "notification_methods": [
     *         "Whatsapp"
     *       ]
     *     }
     *   ],
     *   "hide_signers": true,
     *   "hide_signer_count": false
     * }</pre>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "documents": 1,
     *     "credits": 0.45,
     *     "needs_extra_document": false,
     *     "extra_document_cost": 1,
     *     "total_credits": 0.45,
     *     "breakdown": [
     *       {
     *         "code": "NotificationWhatsapp",
     *         "name": "Whatsapp Notification",
     *         "cost": 0.45,
     *         "quantity": 1,
     *         "unit_cost": 0.45
     *       }
     *     ],
     *     "document_balance": 2,
     *     "credit_balance": 10,
     *     "has_sufficient_resources": true,
     *     "blocking_reason": null,
     *     "message": null
     *   }
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses: 200 Cost estimate and balances; 400 The request was rejected
     * because of its current state or invalid input; 401 Missing or invalid credentials; 403 The
     * free workspace exceeds three signers (<code>FreePlanSignerLimit</code>), the plan lacks a
     * verification or notification method sent (<code>PlanRestricted</code>), or an OAuth app's
     * token lacks <code>documents:write</code> (<code>InsufficientScope</code>); also a deactivated
     * membership or a role; 404 The document is not in the workspace; 500 Unexpected server error.
     * {@link com.assinafy.sdk.exceptions.ApiException#getCode()} returns the refusal code when the
     * API sends one. Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>;
     * 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * <p>Each signer also accepts optional {@code sign_as}, for example
     * {@code "Witness"}; omission defaults to {@code "Sign"}. The capacity appears on the
     * certificate page. See {@link SignerReference#getSignAs()} and {@link #signerCapacities(String)}.</p>
     *
     * @param documentId document to estimate
     * @param request estimate inputs
     * @return the cost breakdown
     * @throws ValidationException if the request, method, signer delivery methods,
     *         certificate/method combination, or required estimate inputs are invalid;
     *         certificate/method errors use
     *         {@link #DIGITAL_CERTIFICATE_REQUIRES_VIRTUAL_METHOD} in {@code getErrors().get("code")}
     */
    public Map<String, Object> estimateCost(String documentId, CreateAssignmentRequest request) {
        String docId = pathSegment(documentId, "Document ID");
        Map<String, Object> body = buildAssignmentPayload(request, true);
        String json = serialise(body);
        return callMap("Failed to estimate assignment cost", () -> http.post("/documents/" + docId + "/assignments/estimate-cost", json));
    }

    /**
     * Return a typed assignment cost estimate.
     *
     * <p>Wire contract, payloads and failures: {@link #estimateCost(String, CreateAssignmentRequest)}.
     * This method converts the same payload to the declared response model.</p>
     *
     * @param documentId document to estimate
     * @param request estimate inputs
     * @return the typed cost breakdown
     */
    public CostEstimate estimateCostTyped(String documentId, CreateAssignmentRequest request) {
        return ResponseHandler.convert(estimateCost(documentId, request), CostEstimate.class);
    }

    /**
     * Preview a pending signer change using the original sender's API key.
     * {@code GET /v1/documents/{documentId}/signers/{signerId}/replacement} has no query or body.
     * <pre>{"status":200,"message":"","data":{"documents":[{"id":"d","name":"Terms.pdf"}],
     *  "channels":["Email"],"credits":0}}</pre>
     * Show the sender all affected documents and the invitation price before confirming.
     *
     * @param documentId document in the pending request
     * @param signerId current signer's contact ID
     * @return ordered documents, required channels and invitation cost
     * @throws ValidationException for invalid identifiers
     * @throws com.assinafy.sdk.exceptions.ApiException for invalid credentials (401), plan or
     *         access restrictions (403), absent pending participant (404) or server failure (500)
     */
    public SignerReplacementPreview previewReplacement(String documentId, String signerId) {
        String path = replacementPath(documentId, signerId);
        return call("Failed to preview signer replacement", () -> http.get(path), SignerReplacementPreview.class);
    }

    /**
     * Replace a pending signer with an existing workspace contact using the original sender's API key.
     * {@code POST /v1/documents/{documentId}/signers/{signerId}/replacement} takes JSON.
     * <pre>{"document_ids":["d"],"signer_id":"new","reason":"New representative","max_total_credits":0}</pre>
     * Success returns {@code {"status":200,"message":"","data":[]}}. Existing signatures,
     * placements and steps remain. After a conflict, obtain a fresh preview and confirmation.
     *
     * @param documentId document used for the preview
     * @param signerId current signer to replace
     * @param replacementId different workspace contact reachable on all previewed channels
     * @param documentIds all pending document IDs in {@link #previewReplacement(String, String)} order
     * @param reason plain text for the activity history, 1 to 255 Unicode characters
     * @param maxTotalCredits nonnegative invitation charge limit, or null to omit
     * @throws ValidationException for invalid identifiers, reason or credit ceiling
     * @throws com.assinafy.sdk.exceptions.ApiException for invalid credentials (401), plan or
     *         access restrictions (403), changed scope, recipient or cost (409) or server failure (500)
     */
    public void replaceSigner(String documentId, String signerId, String replacementId,
                              List<String> documentIds, String reason, BigDecimal maxTotalCredits) {
        String path = replacementPath(documentId, signerId);
        Map<String, Object> body = transferPayload(documentIds, reason);
        requireId(replacementId, "Replacement signer ID");
        if (signerId.strip().equalsIgnoreCase(replacementId.strip())) {
            throw new ValidationException("Replacement signer must be a different contact");
        }
        SigningRules.validateCreditCeiling(maxTotalCredits);
        body.put("signer_id", replacementId);
        if (maxTotalCredits != null) body.put("max_total_credits", maxTotalCredits);
        String json = serialise(body);
        callVoid("Failed to replace signer", () -> http.post(path, json));
    }

    private String replacementPath(String documentId, String signerId) {
        return "/documents/" + pathSegment(documentId, "Document ID")
                + "/signers/" + pathSegment(signerId, "Signer ID") + "/replacement";
    }

    /**
     * Update an assignment's expiration. Passing {@code expiresAt = null} sends
     * {@code expires_at: null} to clear it. The API emails only pending signers already
     * invited by email whose turn has arrived, and nobody when the date is unchanged. A 503 may leave the change saved with
     * some signers uninformed. Read the assignment before retrying. The default transport
     * never automatically replays this change.
     *
     * <p><strong>HTTP:</strong> <code>PUT
     * /v1/documents/{documentId}/assignments/{assignmentId}/reset-expiration</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>documentId</code> (path, required): Document ID.</li>
     * <li><code>assignmentId</code> (path, required): The assignment ID.</li>
     * </ul>
     * <p>Request body: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "expires_at": "2030-10-05T12:00:00Z"
     * }</pre>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "resource": "assignment",
     *     "id": "615606ef81d199996981dbce",
     *     "document_id": "615601fab04c0a3147bb1246",
     *     "created_at": "2026-06-03T03:54:16Z",
     *     "sender_email": "sender@example.invalid",
     *     "method": "virtual",
     *     "expires_at": null,
     *     "message": null,
     *     "signers": [
     *       {
     *         "resource": "signer",
     *         "id": "62d6ee35c7741ca4006b9e11",
     *         "full_name": "John Signer",
     *         "email": null,
     *         "whatsapp_phone_number": null,
     *         "has_accepted_terms": false,
     *         "verification_method": null,
     *         "notification_methods": null,
     *         "step": null,
     *         "notified": null,
     *         "completed": null,
     *         "notification_history": null
     *       }
     *     ],
     *     "copy_receivers": [
     *       {}
     *     ],
     *     "items": [
     *       {
     *         "id": "id_example",
     *         "page": null,
     *         "signer": {},
     *         "field": null,
     *         "display_settings": null,
     *         "value": null,
     *         "completed": false
     *       }
     *     ],
     *     "summary": {
     *       "signer_count": 1,
     *       "completed_count": 0,
     *       "signers": [
     *         {}
     *       ]
     *     },
     *     "signing_urls": [
     *       {
     *         "signer_id": "signer_id_example",
     *         "url": "https://api.assinafy.com.br/v1/sign/doc1?email=joe@example.invalid"
     *       }
     *     ]
     *   }
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses: 200 The updated assignment; 400 One or more fields failed
     * validation; 401 Missing or invalid credentials; 404 The requested resource does not exist;
     * 500 Unexpected server error. Non-2xx HTTP or numeric envelope statuses raise
     * <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param documentId owning document ID
     * @param assignmentId assignment ID
     * @param expiresAt new ISO-8601 date or date-time at least one hour ahead, or {@code null} to
     *                  remove it
     * @return the updated assignment
     */
    public Assignment resetExpiration(String documentId, String assignmentId, String expiresAt) {
        String docId = pathSegment(documentId, "Document ID");
        String asgId = pathSegment(assignmentId, "Assignment ID");
        requireExpiration(expiresAt);
        Map<String, Object> body = new HashMap<>();
        body.put("expires_at", expiresAt);
        String json = serialise(body);
        return call("Failed to update assignment expiration",
                () -> http.put("/documents/" + docId + "/assignments/" + asgId + "/reset-expiration", json),
                Assignment.class);
    }

    /**
     * Resend the signature-request notification to one signer of an assignment
     * ({@code PUT /documents/{documentId}/assignments/{assignmentId}/signers/{signerId}/resend}).
     *
     * <p><strong>HTTP:</strong> <code>PUT
     * /v1/documents/{documentId}/assignments/{assignmentId}/signers/{signerId}/resend</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>documentId</code> (path, required): Document ID.</li>
     * <li><code>assignmentId</code> (path, required): The assignment ID.</li>
     * <li><code>signerId</code> (path, required): The signer ID.</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "is_sent": false,
     *     "document_id": "document_id_example",
     *     "signer_id": "signer_id_example"
     *   }
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses: 200 Resend result; 400 The document is not pending signature or
     * its deadline (<code>expires_at</code>) has passed, the signer is not part of the assignment,
     * has already signed, or waits for an earlier signing step; the signer was reminded less than 2
     * minutes ago, or is being reminded now, or the workspace already reminded them 10 times in the
     * 24 hours since the first of those reminders (one that may have gone out counts; the signer
     * asking for their link again doesn't; for a document of an envelope, a reminder through the
     * envelope or any of its documents counts); or the account lacks credits for the reminder; 401
     * Missing or invalid credentials; 403 Authenticated but not allowed to perform this action; 404
     * The assignment or signer was not found on this document; 429 daily email allowance exhausted;
     * 500 unexpected server error. A 503 checking email capacity counts against both reminder
     * limits even though the email was not sent. {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the refusal code when the API
     * sends one. Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; 401/403
     * raise <code>AuthenticationException</code>, 429 raises <code>RateLimitException</code>, and
     * I/O failures raise <code>NetworkException</code>. Invalid local arguments raise
     * <code>ValidationException</code> before a request.</p>
     *
     * @param documentId owning document ID
     * @param assignmentId assignment ID
     * @param signerId recipient signer ID
     * @return resend status and delivery details
     */
    public ResendNotificationResponse resendNotification(String documentId, String assignmentId, String signerId) {
        String docId = pathSegment(documentId, "Document ID");
        String asgId = pathSegment(assignmentId, "Assignment ID");
        String sid = pathSegment(signerId, "Signer ID");
        return call("Failed to resend signer notification",
                () -> http.put("/documents/" + docId + "/assignments/" + asgId + "/signers/" + sid + "/resend", null),
                ResendNotificationResponse.class);
    }

    /**
     * Estimate the credit cost of resending a signer notification, without sending it
     * ({@code POST /documents/{documentId}/assignments/{assignmentId}/signers/{signerId}/estimate-resend-cost}).
     *
     * <p><strong>HTTP:</strong> <code>POST
     * /v1/documents/{documentId}/assignments/{assignmentId}/signers/{signerId}/estimate-resend-cost</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>documentId</code> (path, required): Document ID.</li>
     * <li><code>assignmentId</code> (path, required): The assignment ID.</li>
     * <li><code>signerId</code> (path, required): The signer ID.</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "total": 0.45,
     *     "breakdown": [
     *       {
     *         "code": "NotificationWhatsappResend",
     *         "name": "Whatsapp Notification Resend",
     *         "cost": 0.45
     *       }
     *     ],
     *     "credit_balance": 10,
     *     "has_sufficient_credits": true
     *   }
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses: 200 Cost estimate; 401 Missing or invalid credentials;
     * 404 Resource missing or outside team visibility; 500
     * Unexpected server error. Non-2xx HTTP or numeric envelope statuses raise
     * <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param documentId owning document ID
     * @param assignmentId assignment ID
     * @param signerId recipient signer ID
     * @return the resend cost breakdown
     */
    public Map<String, Object> estimateResendCost(String documentId, String assignmentId, String signerId) {
        String docId = pathSegment(documentId, "Document ID");
        String asgId = pathSegment(assignmentId, "Assignment ID");
        String sid = pathSegment(signerId, "Signer ID");
        return callMap("Failed to estimate resend cost",
                () -> http.post("/documents/" + docId + "/assignments/" + asgId + "/signers/" + sid + "/estimate-resend-cost", null));
    }

    /**
     * Return a typed resend cost estimate.
     *
     * <p>Wire contract, payloads and failures: {@link #estimateResendCost(String, String, String)}.
     * This method converts the same payload to the declared response model.</p>
     *
     * @param documentId owning document ID
     * @param assignmentId assignment ID
     * @param signerId recipient signer ID
     * @return the typed resend cost breakdown
     */
    public ResendCostEstimate estimateResendCostTyped(String documentId, String assignmentId, String signerId) {
        return ResponseHandler.convert(
                estimateResendCost(documentId, assignmentId, signerId), ResendCostEstimate.class);
    }

    /**
     * Declines an assignment using the signer's invitation code and a nonblank
     * {@code declineReason}. The API returns 400 if this signer has already signed.
     *
     * <p>Maps to {@code PUT /documents/{documentId}/assignments/{assignmentId}/reject}.
     *
     * <p><strong>HTTP:</strong> <code>PUT /v1/documents/{documentId}/assignments/{assignmentId}/reject</code>.
     * <strong>Authentication:</strong> <code>signer-access-code</code> query credential.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>documentId</code> (path, required): Document ID.</li>
     * <li><code>assignmentId</code> (path, required): The assignment ID.</li>
     * </ul>
     * <p>Request body: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "decline_reason": "I do not agree with clause 2."
     * }</pre>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": []
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses: 200 Assignment declined; 400 <code>decline_reason</code> is
     * missing or longer than 2000 characters, the assignment or the document is no longer pending,
     * the signer's code or identity check is not done yet (<code>EmailVerificationRequired</code>,
     * <code>WhatsappVerificationRequired</code>, <code>IdentityVerificationRequired</code>), a
     * digital-certificate signer has not confirmed their data (<code>SignerDataUnconfirmed</code>)
     * or accepted the terms (<code>TermsNotAccepted</code>), or the signer's step has not started
     * yet (sequential signing); 401 Missing or invalid credentials; 404 The assignment is not the
     * one of the signer's request: the access code's own or, with the code of a document of an
     * envelope, the one on the document the route names; or the route names a document outside the
     * code's envelope, or one the signer is not on; 410 With a signer access code: the code is
     * closed, because its signer finished (for a document of an envelope, every document of it they
     * are on) more than 30 minutes ago. It still shows the signer's status and asks for the
     * certified copy (<code>GET /v1/sign</code>); 500 Unexpected server error. {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the refusal code when the API
     * sends one. Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; 401/403
     * raise <code>AuthenticationException</code>, 429 raises <code>RateLimitException</code>, and
     * I/O failures raise <code>NetworkException</code>. Invalid local arguments raise
     * <code>ValidationException</code> before a request.</p>
     *
     * @param documentId owning document ID
     * @param assignmentId assignment ID
     * @param signerAccessCode signer invitation access code
     * @param declineReason nonblank reason for declining
     * @return the response data as a map; the API's success data is an empty array, so the map is
     *         exactly {@code {"data": []}}
     * @throws ValidationException if an identifier, access code, or reason is blank
     */
    public Map<String, Object> decline(String documentId, String assignmentId, String signerAccessCode, String declineReason) {
        String docId = pathSegment(documentId, "Document ID");
        String asgId = pathSegment(assignmentId, "Assignment ID");
        requireId(signerAccessCode, "Signer access code");
        requireText(declineReason, "Decline reason", 2000);
        String json = serialise(Map.of("decline_reason", declineReason));
        return callMap("Failed to decline assignment",
                () -> http.put(withAccessCode(
                        "/documents/" + docId + "/assignments/" + asgId + "/reject", signerAccessCode),
                        json));
    }

    /**
     * Inspect WhatsApp notification delivery status for an assignment. Returns one entry per
     * tracked notification.
     *
     * <p>Maps to {@code GET /documents/{documentId}/assignments/{assignmentId}/whatsapp-notifications}.
     *
     * <p><strong>HTTP:</strong> <code>GET
     * /v1/documents/{documentId}/assignments/{assignmentId}/whatsapp-notifications</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>documentId</code> (path, required): Document ID.</li>
     * <li><code>assignmentId</code> (path, required): The assignment ID.</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": [
     *     {
     *       "sent_at": 1710000000,
     *       "header": "Documento para assinatura: Contrato de Servico",
     *       "body": "body_example",
     *       "buttons": [
     *         {
     *           "text": "Abrir documento"
     *         }
     *       ],
     *       "phone_number": "+15555550123",
     *       "signer_id": "a51edaee68a7"
     *     }
     *   ]
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses: 200 WhatsApp notifications; 401 Missing or invalid credentials;
     * 404 Resource missing or outside team visibility; 500 Unexpected server error.
     * Non-2xx HTTP or numeric envelope statuses raise
     * <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param documentId owning document ID
     * @param assignmentId assignment ID
     * @return raw notification delivery entries
     */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> getWhatsappNotifications(String documentId, String assignmentId) {
        String docId = pathSegment(documentId, "Document ID");
        String asgId = pathSegment(assignmentId, "Assignment ID");
        PaginatedResult<?> result = callList("Failed to fetch WhatsApp notifications",
                () -> http.get("/documents/" + docId + "/assignments/" + asgId + "/whatsapp-notifications"),
                Map.class);
        return (List<Map<String, Object>>) (List<?>) result.getData();
    }

    /**
     * Return typed WhatsApp delivery entries.
     *
     * <p>Wire contract, payloads and failures: {@link #getWhatsappNotifications(String, String)}.
     * This method converts the same payload to the declared response model.</p>
     *
     * @param documentId owning document ID
     * @param assignmentId assignment ID
     * @return typed notification delivery entries
     */
    public List<WhatsappNotification> getWhatsappNotificationsTyped(String documentId, String assignmentId) {
        return getWhatsappNotifications(documentId, assignmentId).stream()
                .map(item -> ResponseHandler.convert(item, WhatsappNotification.class))
                .toList();
    }

    /**
     * Signer-facing fetch of the document + assignment to be signed.
     *
     * <p>Maps to {@code GET /sign?signer-access-code={code}}.
     *
     * <p>Wire contract, payloads and failures: {@link #getForSigner(String, Boolean)}.</p>
     *
     * @param signerAccessCode signer invitation access code
     * @return raw document and assignment data
     */
    public Map<String, Object> getForSigner(String signerAccessCode) {
        return getForSigner(signerAccessCode, null);
    }

    /**
     * Return typed signer-facing document details.
     *
     * <p>Wire contract, payloads and failures: {@link #getForSignerTyped(String, Boolean)}.</p>
     *
     * @param signerAccessCode signer invitation access code
     * @return typed document and assignment data
     */
    public Document getForSignerTyped(String signerAccessCode) {
        return getForSignerTyped(signerAccessCode, null);
    }

    /**
     * Fetch the signer document and optionally send the documented terms-acceptance flag.
     * Digital-certificate signers must normally accept terms through {@code acceptTerms} before
     * this call because the document gate runs first.
     *
     * The optional {@code current_signer.role} and {@code current_signer.allow_handoff}
     * describe this participant. Check {@link SignerResource#getWorkflow(String)} after
     * verification for the current transfer scope.
     *
     * <p><strong>HTTP:</strong> <code>GET /v1/sign</code>.
     * <strong>Authentication:</strong> <code>signer-access-code</code> query credential.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>has_accepted_terms</code> (query, optional): Set true to record terms acceptance.</li>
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
     * <p>Documented HTTP statuses: 200 The document with the signer's assignment; 400 A
     * digital-certificate signer has not yet confirmed their data
     * (<code>SignerDataUnconfirmed</code>) or accepted the terms (<code>TermsNotAccepted</code>),
     * the signer's code or identity check is not done yet (<code>EmailVerificationRequired</code>,
     * <code>WhatsappVerificationRequired</code>, <code>IdentityVerificationRequired</code>), the
     * signer's step has not started yet (sequential signing), or, with the code of a document of an
     * envelope, <code>document_id</code> is no document id; 401 Missing or invalid credentials; 404
     * <code>document_id</code> names a document outside the code's envelope, or one the signer is
     * not on; or the workspace deleted the document while the code is still open; 409
     * <code>DocumentNotReady</code>: the document is still being prepared, retry with backoff.
     * <code>DocumentClosed</code>: it closed (declined, cancelled, expired or failed) and won't
     * open again, don't retry; the message names its status; 500 Unexpected server error. {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the refusal code when the API
     * sends one. Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; 401/403
     * raise <code>AuthenticationException</code>, 429 raises <code>RateLimitException</code>, and
     * I/O failures raise <code>NetworkException</code>. Invalid local arguments raise
     * <code>ValidationException</code> before a request.</p>
     *
     * @param signerAccessCode signer invitation access code
     * @param hasAcceptedTerms optional terms-acceptance flag
     * @return raw document and assignment data
     */
    public Map<String, Object> getForSigner(String signerAccessCode, Boolean hasAcceptedTerms) {
        return getForSigner(signerAccessCode, hasAcceptedTerms, null, false);
    }

    /**
     * Opens a document of the signer's envelope using the original invitation code.
     * {@code GET /v1/sign?signer-access-code=...&document_id=...&expand=envelope}, no body.
     * Payload and failures follow {@link #getForSigner(String, Boolean)}; data additionally
     * includes current_signer, is_signer_access_closed, certified_copy and, when requested,
     * nullable {@code envelope: {id, name}}. A document outside the envelope returns 404.
     * @param signerAccessCode original invitation code
     * @param hasAcceptedTerms optional acceptance flag
     * @param documentId optional other document of this envelope
     * @param includeEnvelope whether to include envelope ID and name
     * @return signer document data, including closed-access and certified-copy availability
     */
    public Map<String, Object> getForSigner(String signerAccessCode, Boolean hasAcceptedTerms,
                                           String documentId, boolean includeEnvelope) {
        return getForSigner(signerAccessCode, hasAcceptedTerms, documentId, includeEnvelope, false);
    }

    /**
     * GET /v1/sign with optional expansions. See {@link #getForSigner(String, Boolean, String, boolean)}
     * for the request, response and errors. On an open code, {@code expand=require_scroll_to_end}
     * adds a boolean to the document. An absent field gives no scroll information.
     * @param signerAccessCode original invitation code
     * @param hasAcceptedTerms optional acceptance flag
     * @param documentId optional document of the same envelope
     * @param includeEnvelope request envelope membership
     * @param includeScrollRequirement request the signing page's scroll requirement
     * @return signer document with requested expansions
     */
    public Map<String, Object> getForSigner(String signerAccessCode, Boolean hasAcceptedTerms,
                                           String documentId, boolean includeEnvelope,
                                           boolean includeScrollRequirement) {
        requireId(signerAccessCode, "Signer access code");
        String path = withAccessCode("/sign", signerAccessCode);
        if (hasAcceptedTerms != null) path += "&has_accepted_terms=" + hasAcceptedTerms;
        if (documentId != null) path += "&document_id=" + encode(requireId(documentId, "Document ID"));
        if (includeEnvelope) path += "&expand=envelope";
        if (includeScrollRequirement) path += includeEnvelope ? ",require_scroll_to_end" : "&expand=require_scroll_to_end";
        String finalPath = path;
        return callMap("Failed to fetch signer assignment",
                () -> http.get(finalPath));
    }

    /**
     * Return typed signer-facing document details with an optional terms flag.
     *
     * <p>Wire contract, payloads and failures: {@link #getForSigner(String, Boolean)}.
     * This method converts the same payload to the declared response model.</p>
     *
     * @param signerAccessCode signer invitation access code
     * @param hasAcceptedTerms optional terms-acceptance flag
     * @return typed document and assignment data
     */
    public Document getForSignerTyped(String signerAccessCode, Boolean hasAcceptedTerms) {
        return ResponseHandler.convert(getForSigner(signerAccessCode, hasAcceptedTerms), Document.class);
    }

    /**
     * Typed form of {@link #getForSigner(String, Boolean, String, boolean)} with the same wire contract.
     * @param signerAccessCode original invitation code
     * @param hasAcceptedTerms optional acceptance flag
     * @param documentId optional document of the same envelope
     * @param includeEnvelope whether to include envelope membership
     * @return the signer document
     */
    public Document getForSignerTyped(String signerAccessCode, Boolean hasAcceptedTerms,
                                      String documentId, boolean includeEnvelope) {
        return getForSignerTyped(signerAccessCode, hasAcceptedTerms, documentId, includeEnvelope, false);
    }

    /**
     * GET /v1/sign with optional expansions. See {@link #getForSigner(String, Boolean, String, boolean)}
     * for the request, response and errors. On an open code, {@code expand=require_scroll_to_end}
     * adds a boolean to the document. An absent field gives no scroll information.
     * @param signerAccessCode original invitation code
     * @param hasAcceptedTerms optional acceptance flag
     * @param documentId optional document of the same envelope
     * @param includeEnvelope request envelope membership
     * @param includeScrollRequirement request the signing page's scroll requirement
     * @return signer document with requested expansions
     */
    public Document getForSignerTyped(String signerAccessCode, Boolean hasAcceptedTerms,
                                      String documentId, boolean includeEnvelope,
                                      boolean includeScrollRequirement) {
        return ResponseHandler.convert(getForSigner(signerAccessCode, hasAcceptedTerms, documentId,
                includeEnvelope, includeScrollRequirement), Document.class);
    }

    /**
     * Signer-facing submission of completed assignment items. When
     * {@code require_signature_image} is true, a missing signature image returns
     * {@code 400 SignatureMissing}. Collect fields may also require initials ({@code InitialsMissing}).
     *
     * <p>Maps to {@code POST /documents/{documentId}/assignments/{assignmentId}?signer-access-code={code}}.
     *
     * <p><strong>HTTP:</strong> <code>POST /v1/documents/{documentId}/assignments/{assignmentId}</code>.
     * <strong>Authentication:</strong> <code>signer-access-code</code> query credential.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>documentId</code> (path, required): Document ID.</li>
     * <li><code>assignmentId</code> (path, required): The assignment ID.</li>
     * </ul>
     * <p>Request body: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>[
     *   {
     *     "itemId": "615606efcde1a39c9d21e30e",
     *     "fieldId": "6152120297080d55bdd13197",
     *     "pageId": "615213ed81b071f4293b2fc2",
     *     "value": true
     *   }
     * ]</pre>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {}
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses: 200 Signing result: the assignment as the signer reads it in
     * their list of documents, with no <code>signing_urls</code>, only their own
     * <code>items</code>, and the other parties' contact details and ID number null; 400 Signer
     * data must be confirmed before signing (virtual assignments;
     * <code>SignerDataUnconfirmed</code>), the signer's code was not verified
     * (<code>EmailVerificationRequired</code>, <code>WhatsappVerificationRequired</code>,
     * <code>IdentityVerificationRequired</code>), a digital-certificate signer has not accepted the
     * terms (<code>TermsNotAccepted</code>), the signer has no stored <code>signature</code> or
     * <code>initial</code> image (collect assignments), the signer must sign with a digital
     * certificate through the digital certificate endpoints
     * (<code>DigitalCertificateRequired</code>), an entry names a page, field or item that is not
     * one of this signer's, the entries leave out a field the signer must give (named in the
     * message), or the signer's step has not started yet (sequential signing). Nothing is signed
     * when an entry is refused; 401 Missing or invalid credentials; 404 The assignment is not the
     * one of the signer's request: the access code's own or, with the code of a document of an
     * envelope, the one on the document the route names; or the route names a document outside the
     * code's envelope, or one the signer is not on; 409 <code>DocumentNotReady</code>: the document
     * can't be signed now: still being prepared (retry with backoff), held for an identity review,
     * or being certificated. <code>DocumentClosed</code>: it closed (declined, cancelled, expired
     * or failed, or certificated) and won't open again, don't retry; the message names its status;
     * 410 With a signer access code: the code is closed, because its signer finished (for a
     * document of an envelope, every document of it they are on) more than 30 minutes ago. It still
     * shows the signer's status and asks for the certified copy (<code>GET /v1/sign</code>); 500
     * Unexpected server error. {@link com.assinafy.sdk.exceptions.ApiException#getCode()} returns
     * the refusal code when the API sends one. Non-2xx HTTP or numeric envelope statuses raise
     * <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param documentId owning document ID
     * @param assignmentId assignment ID
     * @param signerAccessCode signer invitation access code
     * @param items entries with string {@code itemId}, {@code fieldId} and {@code pageId}.
     *              Use the exact offered label for a choice, a JSON boolean for a checkbox
     *              (true when required), and text or a JSON number for a number field.
     *              Omit {@code value} or use null to leave an optional item empty.
     *              Send an empty list for virtual signing.
     * @return the API response payload
     */
    public Map<String, Object> sign(String documentId, String assignmentId, String signerAccessCode,
                                    List<Map<String, Object>> items) {
        return sign(documentId, assignmentId, signerAccessCode, items, false);
    }

    /**
     * Same wire contract as {@link #sign(String, String, String, List)}, with optional
     * {@code scrolled_to_end=true}. Only declare scrolling after the signer reaches the end
     * of every requested document. Missing a required declaration returns 400
     * {@code ScrollToEndRequired}.
     * @param documentId owning document ID
     * @param assignmentId assignment ID
     * @param signerAccessCode signer invitation access code
     * @param items entries with string {@code itemId}, {@code fieldId} and {@code pageId}.
     *              Use the exact offered label for a choice, a JSON boolean for a checkbox
     *              (true when required), and text or a JSON number for a number field.
     *              Omit {@code value} or use null to leave an optional item empty.
     *              Send an empty list for virtual signing.
     * @param scrolledToEnd whether the signing page observed scrolling to the end
     * @return the API response payload
     */
    public Map<String, Object> sign(String documentId, String assignmentId, String signerAccessCode,
                                    List<Map<String, Object>> items, boolean scrolledToEnd) {
        String docId = pathSegment(documentId, "Document ID");
        String asgId = pathSegment(assignmentId, "Assignment ID");
        requireId(signerAccessCode, "Signer access code");
        validateSigningItems(items);
        String json = serialise(items);
        return callMap("Failed to submit signature",
                () -> http.post(signingPath(
                        "/documents/" + docId + "/assignments/" + asgId, signerAccessCode, scrolledToEnd),
                        json));
    }

    /**
     * Read an account review of a signer's identity-document verification.
     * <p><strong>HTTP:</strong>
     * {@code GET /v1/documents/{documentId}/assignments/{assignmentId}/signers/{signerId}/identity-verification}.
     * Uses the configured API key or bearer token; no query or body. InReview permits signing,
     * but certification waits for all account reviews; after signing the document is
     * {@code pending_identity_review}. Directly approved evidence is instead on the
     * {@code signer_identity_verified} activity.</p>
     * <pre>{"status":200,"message":"","data":{"id":"verification-id","status":"InReview",
     * "provider":"AssinafyVerify","verification_method":"IdDocumentFaceMatchBasic",
     * "reason_codes":[{"code":"NAME_MISMATCH","description":"Name differs"}],
     * "evidence_available":true,"expected":{"name":"Maria Silva","cpf":"52998224725"},
     * "document":{"type":"CNH","name":"MARIA SILVA","cpf":"52998224725"},
     * "matches":{"cpf":true,"name":0.52,"birth_date":null},
     * "checks":[{"name":"name","result":"review","score":0.52,"reasons":["NAME_MISMATCH"]}],
     * "images":["document_front","document_back","face"],"ruleset_version":"2026-10-12.2",
     * "evidence_sha256":null,"reviewed_by":null,"reviewed_at":null,
     * "review_note":null,"completed_at":null}}</pre>
     * <p>Documented HTTP statuses: 200 Identity review; 401 Missing or invalid credentials; 403
     * Authenticated but not allowed to perform this action; 404 Assignment, signer or verification
     * not found; 500 Unexpected server error. Non-2xx HTTP or numeric envelope statuses raise
     * <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     * @param documentId document ID
     * @param assignmentId assignment ID
     * @param signerId signer ID
     * @return the unwrapped review summary, without image bytes or biometrics
     * @throws ValidationException if an ID is missing or is a dot traversal segment
     */
    public SignerIdentityReview identityVerification(String documentId, String assignmentId, String signerId) {
        String path = identityVerificationPath(documentId, assignmentId, signerId);
        return call("Failed to fetch signer identity review", () -> http.get(path), SignerIdentityReview.class);
    }

    /**
     * Download identity-review evidence as raw JPEG, PNG or PDF bytes.
     * <p><strong>HTTP:</strong>
     * {@code GET /v1/documents/{documentId}/assignments/{assignmentId}/signers/{signerId}/identity-verification/images/{name}}.
     * Uses the configured API key or bearer token; no body. The name must be listed in the
     * review's images. Images are fetched from the provider and available only during InReview;
     * every image returns 404 after a decision. The server sends {@code Cache-Control: no-store}.</p>
     * <p>Success 200 is binary {@code image/jpeg}, {@code image/png} or {@code
     * application/pdf}.</p>
     * <p>Documented HTTP statuses: 200 The image bytes (<code>image/jpeg</code>,
     * <code>image/png</code>) or the document PDF (<code>application/pdf</code>). Sent with
     * <code>Cache-Control: no-store</code>; 401 Missing or invalid credentials; 403 Authenticated
     * but not allowed to perform this action; 404 Assignment, signer or verification not found, the
     * review is not open, or there is no such image; 500 Unexpected server error. Non-2xx HTTP or
     * numeric envelope statuses raise <code>ApiException</code>; 401/403 raise
     * <code>AuthenticationException</code>, 429 raises <code>RateLimitException</code>, and I/O
     * failures raise <code>NetworkException</code>. Invalid local arguments raise
     * <code>ValidationException</code> before a request.</p>
     * @param documentId document ID
     * @param assignmentId assignment ID
     * @param signerId signer ID
     * @param name document_front, document_back, document_pdf or face
     * @return raw image or PDF bytes; do not persist or cache this evidence
     * @throws ValidationException if an ID or evidence name is invalid
     */
    public byte[] identityVerificationImage(String documentId, String assignmentId, String signerId, String name) {
        String path = identityVerificationPath(documentId, assignmentId, signerId);
        if (name == null || !List.of("document_front", "document_back", "document_pdf", "face").contains(name)) {
            throw new ValidationException("Invalid identity verification image name");
        }
        return callBinary("Failed to download identity verification image",
                () -> http.getBinary(path + "/images/" + name, "image/jpeg, image/png, application/pdf"));
    }

    /**
     * Approve or reject an InReview verification while a document awaits signatures or review.
     * <p><strong>HTTP:</strong>
     * {@code POST /v1/documents/{documentId}/assignments/{assignmentId}/signers/{signerId}/identity-verification/review}.
     * Uses the configured API key or bearer token. JSON body:
     * {@code {"decision":"Approved","note":"Verified independently"}}; note is optional and
     * at most 2000 Unicode characters. It is recorded in activity and sent to the provider, hidden
     * from signers. Approval releases certification after all signatures and reviews. Rejected
     * cancels the document as {@code rejected_by_user} and notifies previously invited signers
     * and all copy receivers. The signer receives no separate review-decision message.</p>
     * <p>Success 200 returns the same complete envelope as {@link #identityVerification(String,
     * String, String)}, with updated status, reviewer, reviewed_at, review_note and empty
     * images.</p>
     * <p>Documented HTTP statuses: 200 Decided; 400 Invalid decision, the verification is not
     * <code>InReview</code>, or the document is no longer awaiting signatures (for a document of an
     * envelope, none of the signer's documents of it is); 401 Missing or invalid credentials; 403
     * Authenticated but not allowed to perform this action; 404 Assignment, signer or verification
     * not found; 500 Unexpected server error. Non-2xx HTTP or numeric envelope statuses raise
     * <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     * @param documentId document ID
     * @param assignmentId assignment ID
     * @param signerId signer ID
     * @param decision Approved or Rejected
     * @param note private note, or null to omit it
     * @return the unwrapped updated review
     * @throws ValidationException if IDs, decision or note are invalid
     */
    public SignerIdentityReview reviewIdentityVerification(String documentId, String assignmentId, String signerId,
                                                         String decision, String note) {
        String path = identityVerificationPath(documentId, assignmentId, signerId) + "/review";
        if (!"Approved".equals(decision) && !"Rejected".equals(decision)) {
            throw new ValidationException("Identity review decision must be Approved or Rejected");
        }
        if (note != null && note.codePointCount(0, note.length()) > 2000) {
            throw new ValidationException("Identity review note must be at most 2000 characters");
        }
        Map<String, Object> body = new HashMap<>();
        body.put("decision", decision);
        if (note != null) body.put("note", note);
        String json = serialise(body);
        return call("Failed to decide signer identity review",
                () -> http.post(path, json), SignerIdentityReview.class);
    }

    /**
     * Get signer capacities.
     *
     * <p>The capacity each signer of the document's assignment signs in, as the sender gave it with
     * <code>sign_as</code> on <strong>Create assignment</strong>: <code>Sign</code> for a signer
     * given none. A contact in two capacities appears twice. In the order <strong>Get document</strong> lists the assignment's signers; an
     * empty list for a document not sent yet. Reachable with the <code>documents:read</code> OAuth
     * scope.</p>
     *
     * <p><strong>HTTP:</strong> <code>GET /v1/documents/{documentId}/signer-capacities</code>.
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
     *       "signer_id": "615605f50e968054a5b7c9b8",
     *       "sign_as": "Witness"
     *     }
     *   ]
     * }</pre>
     * <p>Documented HTTP statuses: 200 The signers' capacities; 401 Missing or invalid credentials;
     * 403 Authenticated but not allowed to perform this action; 404 The document is not in the
     * workspace; 500 Unexpected server error. Non-2xx HTTP or numeric envelope statuses raise
     * <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param documentId document ID
     * @return each signer's capacity, in the assignment's signer order
     * @throws ValidationException if local arguments are invalid
     */
    public List<SignerCapacity> signerCapacities(String documentId) {
        String path = "/documents/" + pathSegment(documentId, "Document ID") + "/signer-capacities";
        return callList("Failed to fetch signer capacities", () -> http.get(path), SignerCapacity.class).getData();
    }

    /**
     * Get notification history with delivery times.
     *
     * <p>Each signer of the document's assignment, in the order <strong>Get document</strong> lists
     * them, with its <code>notification_history</code> as <strong>Get document</strong> gives it,
     * each entry adding <code>delivered_at</code> and <code>opened_at</code>, <code>null</code>
     * until then: an e-mail's first delivery and its first open or click; a WhatsApp message's
     * delivery and read as WhatsApp last reported them. <code>opened_at</code> is a hint, not
     * proof: a mail app or a link scanner can open a message before anyone reads it, and blocked
     * images or WhatsApp read receipts turned off hide an open. An empty list for a document not
     * sent yet. Reachable with the <code>documents:read</code> OAuth scope.</p>
     *
     * <p><strong>HTTP:</strong> <code>GET /v1/documents/{documentId}/notification-history</code>.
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
     *       "signer_id": "615605f50e968054a5b7c9b8",
     *       "notification_history": [
     *         {
     *           "event": "signature_request",
     *           "status": "failed",
     *           "error_code": "MailboxFull",
     *           "error_message": "A caixa de entrada do destinatário está cheia. Peça ao signatário para liberar espaço ou use outro e-mail.",
     *           "sent_at": "2026-07-07T12:00:00Z",
     *           "failed_at": "2026-07-07T12:05:00Z",
     *           "delivered_at": "2026-07-07T12:00:05Z",
     *           "opened_at": "2026-07-07T12:30:00Z"
     *         }
     *       ]
     *     }
     *   ]
     * }</pre>
     * <p>Documented HTTP statuses: 200 The signers' notification history; 401 Missing or invalid
     * credentials; 403 Authenticated but not allowed to perform this action; 404 The document is
     * not in the workspace; 500 Unexpected server error. Non-2xx HTTP or numeric envelope statuses
     * raise <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429
     * raises <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param documentId document ID
     * @return each signer's notification history with delivery and open times
     * @throws ValidationException if local arguments are invalid
     */
    public List<SignerNotificationHistory> notificationHistory(String documentId) {
        String path = "/documents/" + pathSegment(documentId, "Document ID") + "/notification-history";
        return callList("Failed to fetch notification history", () -> http.get(path), SignerNotificationHistory.class).getData();
    }

    private String identityVerificationPath(String documentId, String assignmentId, String signerId) {
        return "/documents/" + pathSegment(documentId, "Document ID")
                + "/assignments/" + pathSegment(assignmentId, "Assignment ID")
                + "/signers/" + pathSegment(signerId, "Signer ID") + "/identity-verification";
    }

    static Map<String, Object> buildAssignmentPayload(CreateAssignmentRequest request, boolean estimate) {
        if (request == null) {
            throw new ValidationException("Assignment request is required");
        }
        String method = request.getMethod();
        SigningRules.validateMethod(method);
        List<SignerReference> signers = request.getSigners();
        if (signers == null) signers = List.of();
        if (signers.isEmpty() && (estimate || !COLLECT.equals(method))) {
            throw new ValidationException(estimate
                    ? "At least one signer is required for a cost estimate"
                    : "At least one signer is required");
        }
        if (!estimate && COLLECT.equals(method)
                && (request.getEntries() == null || request.getEntries().isEmpty())) {
            throw new ValidationException("At least one entry is required for a collect assignment");
        }

        List<Map<String, Object>> normalisedSigners = signers.stream()
                .map(ref -> normaliseSignerRef(ref, estimate))
                .toList();
        SigningRules.validateAssignmentSigners(signers, method != null ? method : VIRTUAL,
                request.getEntries(), estimate, validateApprovers(request.getApprovers()));

        Map<String, Object> body = new HashMap<>();
        if (method != null || !estimate) body.put("method", method != null ? method : VIRTUAL);
        if (!normalisedSigners.isEmpty()) body.put("signers", normalisedSigners);
        if (request.getApprovers() != null) body.put("approvers", request.getApprovers());
        if (request.getAllowHandoff() != null) body.put("allow_handoff", request.getAllowHandoff());
        if (request.getEntries() != null) body.put("entries", request.getEntries());
        SigningRules.putHiddenSigners(body, request.getHideSigners(), request.getHideSignerCount(),
                signers.stream().map(SignerReference::getVerificationMethod));
        if (!estimate) {
            requireExpiration(request.getExpiresAt());
            SigningRules.validateCreditCeiling(request.getMaxTotalCredits());
            SigningRules.validateReminder(request.getReminder());
            if (request.getMaxTotalCredits() != null) body.put("max_total_credits", request.getMaxTotalCredits());
            if (request.getMessage() != null) body.put("message", request.getMessage());
            if (request.getExpiresAt() != null) body.put("expires_at", request.getExpiresAt());
            validateCopyReceivers(request.getCopyReceivers());
            if (request.getCopyReceivers() != null) body.put("copy_receiver_ids", request.getCopyReceivers());
            if (request.getRequireSignatureImage() != null) {
                body.put("require_signature_image", request.getRequireSignatureImage());
            }
            if (request.getRequireScrollToEnd() != null) {
                body.put("require_scroll_to_end", request.getRequireScrollToEnd());
            }
            if (request.getReminder() != null) body.put("reminder", request.getReminder());
        }
        return body;
    }

    private static Map<String, Object> normaliseSignerRef(SignerReference ref, boolean estimate) {
        if (ref == null) throw new ValidationException("Signer reference is required");
        if (!estimate || ref.getId() != null) requireId(ref.getId(), "Signer ID");
        SigningRules.validateDeliveryMethods(ref.getVerificationMethod(), ref.getNotificationMethods());
        SigningRules.validateCapacity(ref.getSignAs());
        SigningRules.validateEmbedded(ref.getEmbedded(), ref.getVerificationMethod());
        if (ref.getStep() != null && ref.getStep() < 1) throw new ValidationException("Signer step must be positive");
        return ResponseHandler.convertToMap(ref);
    }

    private static void validateSigningItems(List<Map<String, Object>> items) {
        if (items == null) throw new ValidationException("Signing items are required");
        for (Map<String, Object> item : items) {
            if (item == null) throw new ValidationException("Signing item is required");
            for (String key : List.of("itemId", "fieldId", "pageId")) {
                if (!(item.get(key) instanceof String)) {
                    throw new ValidationException("Signing item " + key + " must be a string");
                }
            }
            Object value = item.get("value");
            if (value == null || value instanceof String || value instanceof Boolean) continue;
            if (!(value instanceof Number) || value instanceof Double d && !Double.isFinite(d)
                    || value instanceof Float f && !Float.isFinite(f)) {
                throw new ValidationException("Signing item value must be text, a finite number, a boolean or null");
            }
        }
    }
}
