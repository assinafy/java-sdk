package com.assinafy.sdk.resources;

import com.assinafy.sdk.Logger;
import com.assinafy.sdk.models.ResendCostEstimate;
import com.assinafy.sdk.exceptions.ValidationException;
import com.assinafy.sdk.http.ApiHttpClient;
import com.assinafy.sdk.models.CostEstimate;
import com.assinafy.sdk.models.DocumentEnvelope;
import com.assinafy.sdk.models.DocumentActivity;
import com.assinafy.sdk.models.EnvelopeCancellation;
import com.assinafy.sdk.models.EnvelopeResendResult;
import com.assinafy.sdk.models.PaginatedResult;
import com.assinafy.sdk.request.CreateEnvelopeRequest;
import com.assinafy.sdk.request.EnvelopeDocumentRequest;
import com.assinafy.sdk.request.ListParams;
import com.assinafy.sdk.request.SignerReference;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Operations for envelope. */
public class EnvelopeResource extends BaseResource {
    private static final Set<String> UPDATE_FIELDS = Set.of("name", "message", "document_ids");

    /** Creates a resource.
     * @param http transport
     * @param defaultAccountId default workspace ID
     * @param logger optional logger
     */
    public EnvelopeResource(ApiHttpClient http, String defaultAccountId, Logger logger) {
        super(http, defaultAccountId, logger);
    }

    /** Creates a resource with no logger.
     * @param http transport
     * @param defaultAccountId default workspace ID
     */
    public EnvelopeResource(ApiHttpClient http, String defaultAccountId) { super(http, defaultAccountId); }

    /**
     * List envelopes.
     *
     * <p>The workspace's envelopes, the most recent first: each with its documents in order, their
     * statuses and signers, and the counts by status.</p>
     *
     * <p><strong>HTTP:</strong> <code>GET /v1/accounts/{accountId}/envelopes</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>page</code> (query, optional): Page number.</li>
     * <li><code>per-page</code> (query, optional): Records per page: 20 by default, at most 50; a
     * larger value answers 50 a page.</li>
     * <li><code>search</code> (query, optional): Part of the envelope's name.</li>
     * <li><code>status</code> (query, optional): <code>open</code>: envelopes with a document still
     * open; <code>closed</code>: every document signed, declined, cancelled, expired or
     * failed.</li>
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
     *       "resource": "envelope",
     *       "id": "1a2f3c4d5e6f708192a3b4c5d6e",
     *       "name": "Contrato de prestação de serviços",
     *       "message": "Segue o contrato e seus anexos.",
     *       "documents": [
     *         {
     *           "id": "615601fab04c0a3147bb1246",
     *           "position": 1,
     *           "name": "contrato.pdf",
     *           "status": "pending_signature",
     *           "artifacts": {
     *             "original": "https://api.assinafy.com.br/v1/documents/615601fab04c0a3147bb1246/download/original",
     *             "thumbnail": "https://api.assinafy.com.br/v1/documents/615601fab04c0a3147bb1246/thumbnail"
     *           },
     *           "signers": [
     *             {
     *               "id": "fa8c140cb49b79f940aab95fddd",
     *               "full_name": "Ana Souza",
     *               "email": "ana&#64;example.invalid",
     *               "whatsapp_phone_number": "+15555550123",
     *               "completed": false,
     *               "signed_at": "2026-11-06T14:30:00Z"
     *             }
     *           ]
     *         }
     *       ],
     *       "counts": {
     *         "certificated": 1,
     *         "pending_signature": 2
     *       },
     *       "signing_urls": [
     *         {
     *           "signer_id": "signer_id_example",
     *           "url": "https://api.assinafy.com.br/v1/sign/doc1?email=joe&#64;example.invalid",
     *           "embedded": false
     *         }
     *       ],
     *       "created_at": "2026-11-04T12:00:00Z"
     *     }
     *   ]
     * }</pre>
     * <p>Documented HTTP statuses: 200 The workspace's envelopes; 400 A filter refused as sent, an
     * entry of <code>errors</code> each: <code>search</code> (not text), <code>status</code> (other
     * than <code>open</code> or <code>closed</code>); 401 Missing or invalid credentials; 403 An
     * OAuth app's token lacks <code>documents:read</code> (<code>InsufficientScope</code>). Also a
     * member deactivated in the workspace, a workspace scheduled for deletion, or an OAuth token of
     * another workspace; 404 The requested resource does not exist; 500 Unexpected server error.
     * {@link com.assinafy.sdk.exceptions.ApiException#getCode()} returns the refusal code when the
     * API sends one. Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>;
     * 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param params optional search, open/closed status and pagination
     * @param accountId explicit workspace ID, or null for the default
     * @return matching envelopes and pagination metadata
     * @throws ValidationException if local arguments are invalid
     */
    public PaginatedResult<DocumentEnvelope> list(ListParams params, String accountId) {
        String path = envelopesPath(accountId);
        Map<String, Object> query = params != null ? params.toQueryParams() : Map.of();
        Object status = query.get("status");
        if (status != null && !"open".equals(status) && !"closed".equals(status)) {
            throw new ValidationException("Envelope status must be open or closed");
        }
        return callList("Failed to list envelopes", () -> http.get(path, query), DocumentEnvelope.class);
    }

    /** Uses the default account. See {@link list(ListParams, String)}.
     * @param params optional search, open/closed status and pagination
     * @return the unwrapped result
     */
    public PaginatedResult<DocumentEnvelope> list(ListParams params) { return list(params, null); }

    /**
     * Get envelope.
     *
     * <p>One envelope of the workspace: its documents in order, each with its status and signers,
     * and the counts by status.</p>
     *
     * <p><strong>HTTP:</strong> <code>GET /v1/accounts/{accountId}/envelopes/{envelopeId}</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>envelopeId</code> (path, required): The envelope ID.</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented
     * fields; optional fields may be absent or null. The SDK returns the <code>data</code>
     * value.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "resource": "envelope",
     *     "id": "1a2f3c4d5e6f708192a3b4c5d6e",
     *     "name": "Contrato de prestação de serviços",
     *     "message": "Segue o contrato e seus anexos.",
     *     "documents": [
     *       {
     *         "id": "615601fab04c0a3147bb1246",
     *         "position": 1,
     *         "name": "contrato.pdf",
     *         "status": "pending_signature",
     *         "artifacts": {
     *           "original": "https://api.assinafy.com.br/v1/documents/615601fab04c0a3147bb1246/download/original",
     *           "thumbnail": "https://api.assinafy.com.br/v1/documents/615601fab04c0a3147bb1246/thumbnail"
     *         },
     *         "signers": [
     *           {
     *             "id": "fa8c140cb49b79f940aab95fddd",
     *             "full_name": "Ana Souza",
     *             "email": "ana&#64;example.invalid",
     *             "whatsapp_phone_number": "+15555550123",
     *             "completed": false,
     *             "signed_at": "2026-11-06T14:30:00Z"
     *           }
     *         ]
     *       }
     *     ],
     *     "counts": {
     *       "certificated": 1,
     *       "pending_signature": 2
     *     },
     *     "signing_urls": [
     *       {
     *         "signer_id": "signer_id_example",
     *         "url": "https://api.assinafy.com.br/v1/sign/doc1?email=joe&#64;example.invalid",
     *         "embedded": false
     *       }
     *     ],
     *     "created_at": "2026-11-04T12:00:00Z"
     *   }
     * }</pre>
     * <p>Documented HTTP statuses: 200 The envelope; 401 Missing or invalid credentials; 403 An
     * OAuth app's token lacks <code>documents:read</code> (<code>InsufficientScope</code>). Also a
     * member deactivated in the workspace, a workspace scheduled for deletion, or an OAuth token of
     * another workspace; 404 The requested resource does not exist; 500 Unexpected server error.
     * {@link com.assinafy.sdk.exceptions.ApiException#getCode()} returns the refusal code when the
     * API sends one. Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>;
     * 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param envelopeId envelope ID
     * @param accountId explicit workspace ID, or null for the default
     * @return the envelope
     * @throws ValidationException if local arguments are invalid
     */
    public DocumentEnvelope get(String envelopeId, String accountId) {
        String path = envelopePath(envelopeId, accountId);
        return call("Failed to fetch envelope", () -> http.get(path), DocumentEnvelope.class);
    }

    /** Uses the default account. See {@link get(String, String)}.
     * @param envelopeId envelope ID
     * @return the unwrapped result
     */
    public DocumentEnvelope get(String envelopeId) { return get(envelopeId, null); }

    /**
     * Create an envelope. Optional {@code sign_as} applies to every document a signer signs,
     * including documents added later. The same applies to {@code require_signature_image}:
     * true requires a stored signature image except for digital certificate signers.
     * On paid plans, {@code hide_signers: true} hides the signers from each other in messages,
     * signer responses and certified copies. {@code hide_signer_count: true} also hides how many
     * there are and needs {@code hide_signers: true}. Neither accepts a {@code DigitalCertificate}
     * signer. The sender, approvers and copy receivers still see everything.
     * Documents added later take the same settings.
     * List each signer once. Envelopes do not accept steps.
     * On paid plans, {@code allow_handoff} lets eligible signers transfer all pending documents
     * once, with a single invitation at the original channel price. It defaults to false.
     *
     * <p>Send several documents to the same signers at once. Each document gets its own assignment
     * and keeps its own status, certificate and downloads; one invitation goes to each signer,
     * through the methods sent for them, for all the documents they are on, from the first of them.
     * A send that fails is recorded on that signer's request (<code>notification_history</code>)
     * and doesn't undo the envelope: <code>200</code> means the envelope was created, not that
     * every invitation was delivered. The envelope is charged as one document, whatever its
     * documents, each signer's notifications and identity check once for the whole envelope, and
     * each digital-certificate signature on every document it is made on. Every document must be
     * uploaded and processed (<code>metadata_ready</code>) with no assignment, and every listed
     * signer must be on at least one document. Each document is signed on its virtual page or, with
     * <code>collect</code>, on the fields placed on its pages, as on an assignment; a
     * digital-certificate signer signs only virtual documents, alone on each. Needs the Envelopes
     * feature on the workspace's plan (<code>403</code> with code <code>PlanRestricted</code>
     * otherwise). Free workspaces can use up to three distinct signers across the envelope
     * (<code>403 FreePlanSignerLimit</code>). A refused request creates and charges nothing;
     * <code>errors</code> names every field at fault.</p>
     *
     * <p><strong>HTTP:</strong> <code>POST /v1/accounts/{accountId}/envelopes</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>Idempotency-Key</code> (header, optional): Any text, case-sensitive and new for
     * each envelope you mean to create (a UUID, say). Retrying with the same key after a lost
     * response answers the envelope the first request created, and creates and charges nothing,
     * whatever the body says. A key belongs to its workspace and doesn't expire. <code>409</code>
     * with code <code>IdempotencyKeyInUse</code> if the first request is still running: try again.
     * An empty value counts as no key, as on template documents.</li>
     * </ul>
     * <p>Request body: <code>application/json</code>. Illustrative payload with the documented
     * fields; optional fields may be absent or null.</p>
     * <pre>{
     *   "name": "Contrato de prestação de serviços",
     *   "message": "Segue o contrato e seus anexos.",
     *   "max_total_credits": 1.5,
     *   "reminder": "weekly",
     *   "allow_handoff": false,
     *   "require_signature_image": true,
     *   "hide_signers": true,
     *   "hide_signer_count": false,
     *   "signers": [
     *     {
     *       "id": "fa8c140cb49b79f940aab95fddd",
     *       "verification_method": "Email",
     *       "notification_methods": [
     *         "Email"
     *       ],
     *       "sign_as": "Witness",
     *       "embedded": true
     *     }
     *   ],
     *   "documents": [
     *     {
     *       "id": "615601fab04c0a3147bb1246",
     *       "method": "virtual",
     *       "entries": [
     *         {
     *           "page_id": "page_id_example",
     *           "fields": [
     *             {
     *               "signer_id": "signer_id_example",
     *               "field_id": "field_id_example",
     *               "display_settings": {
     *                 "left": 69,
     *                 "top": 282,
     *                 "width": 421,
     *                 "height": 45.86,
     *                 "fontFamily": "Arial",
     *                 "fontSize": 22,
     *                 "backgroundColor": "#D5EBFF"
     *               }
     *             }
     *           ]
     *         }
     *       ],
     *       "signer_ids": [
     *         "fa8c140cb49b79f940aab95fddd"
     *       ],
     *       "expires_at": "2026-12-31T23:59:59Z",
     *       "copy_receiver_ids": [
     *         "cr8c140cb49b79f940aab95fddd"
     *       ]
     *     }
     *   ]
     * }</pre>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented
     * fields; optional fields may be absent or null. The SDK returns the <code>data</code>
     * value.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "resource": "envelope",
     *     "id": "1a2f3c4d5e6f708192a3b4c5d6e",
     *     "name": "Contrato de prestação de serviços",
     *     "message": "Segue o contrato e seus anexos.",
     *     "documents": [
     *       {
     *         "id": "615601fab04c0a3147bb1246",
     *         "position": 1,
     *         "name": "contrato.pdf",
     *         "status": "pending_signature",
     *         "artifacts": {
     *           "original": "https://api.assinafy.com.br/v1/documents/615601fab04c0a3147bb1246/download/original",
     *           "thumbnail": "https://api.assinafy.com.br/v1/documents/615601fab04c0a3147bb1246/thumbnail"
     *         },
     *         "signers": [
     *           {
     *             "id": "fa8c140cb49b79f940aab95fddd",
     *             "full_name": "Ana Souza",
     *             "email": "ana&#64;example.invalid",
     *             "whatsapp_phone_number": "+15555550123",
     *             "completed": false,
     *             "signed_at": "2026-11-06T14:30:00Z"
     *           }
     *         ]
     *       }
     *     ],
     *     "counts": {
     *       "certificated": 1,
     *       "pending_signature": 2
     *     },
     *     "signing_urls": [
     *       {
     *         "signer_id": "signer_id_example",
     *         "url": "https://api.assinafy.com.br/v1/sign/doc1?email=joe&#64;example.invalid",
     *         "embedded": false
     *       }
     *     ],
     *     "created_at": "2026-11-04T12:00:00Z"
     *   }
     * }</pre>
     * <p>Documented HTTP statuses: 200 The created envelope; 400 Refused as sent; nothing was
     * created or charged. Each field at fault is an entry of <code>errors</code> (a list refused as
     * a whole is not read item by item), an item of a list named by its index
     * (<code>documents[1].signer_ids</code>): <code>name</code>; <code>message</code> (not text);
     * <code>signers</code> and <code>documents</code> (missing, empty, not a list, or more than 20
     * signers or 20 documents; <code>documents</code> also when its documents hold more than 2,000
     * fields between them, a virtual document's being one per signer, or more than 100 copy
     * receivers); <code>signers[i].id</code> (missing, listed twice, not a signer of the workspace,
     * or on no document); <code>signers[i].verification_method</code> (not a code);
     * <code>signers[i].notification_methods</code> (not a list of codes);
     * <code>signers[i].step</code> (sent at all); <code>documents[i].id</code> (missing, listed
     * twice, or a document that can't take the assignment: not found, not
     * <code>metadata_ready</code>, or already assigned); <code>documents[i].method</code> (other
     * than <code>virtual</code> or <code>collect</code>); <code>documents[i].entries</code>
     * (missing for <code>collect</code>, or not a list of pages with fields naming their
     * <code>signer_id</code>); <code>documents[i].expires_at</code> (not text, a number or null);
     * <code>documents[i].signer_ids</code> (missing, not a list of ids, a signer not listed once in
     * <code>signers</code>, for <code>collect</code> not exactly the signers on its fields, or a
     * digital-certificate signer on a <code>collect</code> document or with another signer). A page
     * or field the assignment doesn't find on a <code>collect</code> document, a method code the
     * platform doesn't know, a verification and notification that don't pair, a signer without the
     * e-mail or WhatsApp number their method needs, an <code>embedded</code> other than
     * <code>true</code>, <code>false</code>, <code>1</code> or <code>0</code> (<code>null</code>
     * reads as left out, as on an assignment) or set for a signer verified other than by Bypass,
     * Email or WhatsApp, a balance too low for the envelope, an <code>expires_at</code> or
     * <code>copy_receiver_ids</code> the assignment refuses, and a document another request
     * assigned or put back into processing meanwhile answer <code>400</code> with
     * <code>message</code> only, as on an assignment; 401 Missing or invalid credentials; 403 The
     * workspace's plan lacks the Envelopes feature, automatic reminders, a signer's method or
     * embedded signing (<code>PlanRestricted</code>); a free workspace exceeds three signers
     * (<code>FreePlanSignerLimit</code>); or an OAuth app's token lacks
     * <code>documents:write</code> (<code>InsufficientScope</code>). Also a member deactivated in
     * the workspace, a workspace scheduled for deletion, or an OAuth token of another workspace;
     * 404 The requested resource does not exist; 409 The envelope costs more than
     * <code>max_total_credits</code> (<code>CreditCeilingExceeded</code>), or another request with
     * this <code>Idempotency-Key</code> is still running (<code>IdempotencyKeyInUse</code>); 429 A
     * free workspace's daily signer e-mail limit is used up (<code>FreePlanEmailLimit</code>), even
     * when the request sends no notification; the <code>Retry-After</code> header gives the seconds
     * to wait and nothing is created or charged; 500 Unexpected server error.
     * A 503 during the free plan email quota check creates no envelope and incurs no charge. {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the refusal code when the API
     * sends one. Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; 401/403
     * raise <code>AuthenticationException</code>, 429 raises <code>RateLimitException</code>, and
     * I/O failures raise <code>NetworkException</code>. Invalid local arguments raise
     * <code>ValidationException</code> before a request.</p>
     *
     * @param request envelope definition
     * @param accountId explicit workspace ID, or null for the default
     * @param idempotencyKey new key per intended envelope, or null to omit
     * @return the created envelope
     * @throws ValidationException if local arguments are invalid
     */
    public DocumentEnvelope create(CreateEnvelopeRequest request, String accountId, String idempotencyKey) {
        String path = envelopesPath(accountId);
        SigningRules.validateIdempotencyKey(idempotencyKey);
        String json = serialise(envelopePayload(request, false));
        return call("Failed to create envelope", () -> http.post(path, json, idempotencyKey), DocumentEnvelope.class);
    }

    /** Uses the default account. See {@link create(CreateEnvelopeRequest, String, String)}.
     * @param request envelope definition
     * @return the unwrapped result
     */
    public DocumentEnvelope create(CreateEnvelopeRequest request) { return create(request, null, null); }

    /** Uses the default account. See {@link create(CreateEnvelopeRequest, String, String)}.
     * @param request envelope definition
     * @param accountId explicit workspace ID, or null for the default
     * @return the unwrapped result
     */
    public DocumentEnvelope create(CreateEnvelopeRequest request, String accountId) { return create(request, accountId, null); }

    /**
     * Estimate envelope cost. Optional {@code sign_as}, {@code allow_handoff},
     * {@code hide_signers} and {@code hide_signer_count} follow the creation rules.
     *
     * <p>What creating the envelope would cost, creating and charging nothing. Takes the creation
     * body and checks it as creation does (<code>max_total_credits</code> aside); answers as an
     * assignment's estimate: the envelope counts as one document (<code>documents</code> is 1, an
     * extra one when the plan's allowance doesn't cover it), each signer's notifications and
     * identity check count once for the whole envelope, and each digital-certificate signature on
     * every document it is made on, as creation charges them.</p>
     *
     * <p><strong>HTTP:</strong> <code>POST /v1/accounts/{accountId}/envelopes/estimate-cost</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * </ul>
     * <p>Request body: <code>application/json</code>. Illustrative payload with the documented
     * fields; optional fields may be absent or null.</p>
     * <pre>{
     *   "name": "Contrato de prestação de serviços",
     *   "message": "Segue o contrato e seus anexos.",
     *   "reminder": "weekly",
     *   "allow_handoff": false,
     *   "require_signature_image": true,
     *   "hide_signers": true,
     *   "hide_signer_count": false,
     *   "signers": [
     *     {
     *       "id": "fa8c140cb49b79f940aab95fddd",
     *       "verification_method": "Email",
     *       "notification_methods": [
     *         "Email"
     *       ],
     *       "sign_as": "Witness",
     *       "embedded": true
     *     }
     *   ],
     *   "documents": [
     *     {
     *       "id": "615601fab04c0a3147bb1246",
     *       "method": "virtual",
     *       "entries": [
     *         {
     *           "page_id": "page_id_example",
     *           "fields": [
     *             {
     *               "signer_id": "signer_id_example",
     *               "field_id": "field_id_example",
     *               "display_settings": {
     *                 "left": 69,
     *                 "top": 282,
     *                 "width": 421,
     *                 "height": 45.86,
     *                 "fontFamily": "Arial",
     *                 "fontSize": 22,
     *                 "backgroundColor": "#D5EBFF"
     *               }
     *             }
     *           ]
     *         }
     *       ],
     *       "signer_ids": [
     *         "fa8c140cb49b79f940aab95fddd"
     *       ],
     *       "expires_at": "2026-12-31T23:59:59Z",
     *       "copy_receiver_ids": [
     *         "cr8c140cb49b79f940aab95fddd"
     *       ]
     *     }
     *   ]
     * }</pre>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented
     * fields; optional fields may be absent or null. The SDK returns the <code>data</code>
     * value.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "documents": 1,
     *     "credits": 0.9,
     *     "needs_extra_document": true,
     *     "extra_document_cost": 1,
     *     "total_credits": 1.9,
     *     "breakdown": [
     *       {
     *         "code": "NotificationWhatsapp",
     *         "name": "Whatsapp Notification",
     *         "cost": 0.9,
     *         "quantity": 2,
     *         "unit_cost": 0.45
     *       }
     *     ],
     *     "document_balance": 0,
     *     "credit_balance": 10,
     *     "has_sufficient_resources": true,
     *     "blocking_reason": null,
     *     "message": "message_example"
     *   }
     * }</pre>
     * <p>Documented HTTP statuses: 200 Cost estimate and balances; 400 Refused on the same fields
     * as creation, in <code>errors</code>, and with <code>message</code> alone for a method the
     * platform does not know or a pairing it refuses. What creation checks while it creates each
     * document (a signer's missing contact, a page or field not found, the balance) is not checked
     * here: <code>has_sufficient_resources</code> says what the balance allows; 401 Missing or
     * invalid credentials; 403 The workspace's plan lacks the Envelopes feature, or a signer's
     * method or embedded signing the plan lacks (<code>PlanRestricted</code>); a free workspace
     * exceeds three signers (<code>FreePlanSignerLimit</code>); or an OAuth app's token lacks
     * <code>documents:write</code> (<code>InsufficientScope</code>). Also a member deactivated in
     * the workspace, a workspace scheduled for deletion, or an OAuth token of another workspace;
     * 404 The requested resource does not exist; 500 Unexpected server error. {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the refusal code when the API
     * sends one. Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; 401/403
     * raise <code>AuthenticationException</code>, 429 raises <code>RateLimitException</code>, and
     * I/O failures raise <code>NetworkException</code>. Invalid local arguments raise
     * <code>ValidationException</code> before a request.</p>
     *
     * @param request same definition as creation; credit ceiling ignored
     * @param accountId explicit workspace ID, or null for the default
     * @return the cost breakdown and balances
     * @throws ValidationException if local arguments are invalid
     */
    public CostEstimate estimateCost(CreateEnvelopeRequest request, String accountId) {
        String path = envelopesPath(accountId) + "/estimate-cost";
        String json = serialise(envelopePayload(request, true));
        return call("Failed to estimate envelope cost", () -> http.post(path, json), CostEstimate.class);
    }

    /** Uses the default account. See {@link estimateCost(CreateEnvelopeRequest, String)}.
     * @param request same definition as creation; credit ceiling ignored
     * @return the unwrapped result
     */
    public CostEstimate estimateCost(CreateEnvelopeRequest request) { return estimateCost(request, null); }

    /**
     * Update envelope.
     *
     * <p>Rename the envelope, change its message or put its documents in a new order; send only
     * what changes. Nothing is sent to anyone: the reads and every notice sent from then on (a
     * reminder, a cancel, a document added) use the new name, message and order. The message is
     * also each document's assignment <code>message</code>. Works on a closed envelope too. A
     * refused request changes nothing; <code>errors</code> names every field at fault.</p>
     *
     * <p><strong>HTTP:</strong> <code>PATCH /v1/accounts/{accountId}/envelopes/{envelopeId}</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>envelopeId</code> (path, required): The envelope ID.</li>
     * </ul>
     * <p>Request body: <code>application/json</code>. Illustrative payload with the documented
     * fields; optional fields may be absent or null.</p>
     * <pre>{
     *   "name": "Contrato de prestação de serviços",
     *   "message": "Segue o contrato e seus anexos.",
     *   "document_ids": [
     *     "615601fab04c0a3147bb1246",
     *     "615601fab04c0a3147bb1247"
     *   ]
     * }</pre>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented
     * fields; optional fields may be absent or null. The SDK returns the <code>data</code>
     * value.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "resource": "envelope",
     *     "id": "1a2f3c4d5e6f708192a3b4c5d6e",
     *     "name": "Contrato de prestação de serviços",
     *     "message": "Segue o contrato e seus anexos.",
     *     "documents": [
     *       {
     *         "id": "615601fab04c0a3147bb1246",
     *         "position": 1,
     *         "name": "contrato.pdf",
     *         "status": "pending_signature",
     *         "artifacts": {
     *           "original": "https://api.assinafy.com.br/v1/documents/615601fab04c0a3147bb1246/download/original",
     *           "thumbnail": "https://api.assinafy.com.br/v1/documents/615601fab04c0a3147bb1246/thumbnail"
     *         },
     *         "signers": [
     *           {
     *             "id": "fa8c140cb49b79f940aab95fddd",
     *             "full_name": "Ana Souza",
     *             "email": "ana&#64;example.invalid",
     *             "whatsapp_phone_number": "+15555550123",
     *             "completed": false,
     *             "signed_at": "2026-11-06T14:30:00Z"
     *           }
     *         ]
     *       }
     *     ],
     *     "counts": {
     *       "certificated": 1,
     *       "pending_signature": 2
     *     },
     *     "signing_urls": [
     *       {
     *         "signer_id": "signer_id_example",
     *         "url": "https://api.assinafy.com.br/v1/sign/doc1?email=joe&#64;example.invalid",
     *         "embedded": false
     *       }
     *     ],
     *     "created_at": "2026-11-04T12:00:00Z"
     *   }
     * }</pre>
     * <p>Documented HTTP statuses: 200 The envelope as changed; 400 Refused as sent; nothing
     * changed. Each field at fault is an entry of <code>errors</code>: <code>name</code> (empty,
     * not text, over 255 characters, or holding <code>&lt;</code>), <code>message</code> (not
     * text), <code>document_ids</code> (empty, or not a list of every document of the envelope,
     * each once); 401 Missing or invalid credentials; 403 An OAuth app's token lacks
     * <code>documents:write</code> (<code>InsufficientScope</code>). Also a member deactivated in
     * the workspace, a workspace scheduled for deletion, or an OAuth token of another workspace;
     * 404 The requested resource does not exist; 500 Unexpected server error. {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the refusal code when the API
     * sends one. Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; 401/403
     * raise <code>AuthenticationException</code>, 429 raises <code>RateLimitException</code>, and
     * I/O failures raise <code>NetworkException</code>. Invalid local arguments raise
     * <code>ValidationException</code> before a request.</p>
     *
     * @param envelopeId envelope ID
     * @param changes name, message (including explicit null), and/or document_ids in desired order
     * @param accountId explicit workspace ID, or null for the default
     * @return the envelope as changed
     * @throws ValidationException if local arguments are invalid
     */
    public DocumentEnvelope update(String envelopeId, Map<String, Object> changes, String accountId) {
        String path = envelopePath(envelopeId, accountId);
        if (changes == null || changes.isEmpty()) throw new ValidationException("Envelope changes are required");
        Map<String, Object> body = new LinkedHashMap<>(changes);
        for (String key : body.keySet()) {
            if (!UPDATE_FIELDS.contains(key == null ? "" : key)) {
                throw new ValidationException("Unknown envelope field");
            }
        }
        if (body.containsKey("name")) validateName(body.get("name"));
        if (body.containsKey("message") && body.get("message") != null && !(body.get("message") instanceof String)) {
            throw new ValidationException("Envelope message must be text or null");
        }
        if (body.containsKey("document_ids")) requireUniqueIds(body.get("document_ids"), "Document IDs", false);
        String json = serialise(body);
        return call("Failed to update envelope", () -> http.patch(path, json), DocumentEnvelope.class);
    }

    /** Uses the default account. See {@link update(String, Map<String, Object>, String)}.
     * @param envelopeId envelope ID
     * @param changes name, message (including explicit null), and/or document_ids in desired order
     * @return the unwrapped result
     */
    public DocumentEnvelope update(String envelopeId, Map<String, Object> changes) { return update(envelopeId, changes, null); }

    /**
     * Delete envelope.
     *
     * <p>Delete an envelope once every document of it is closed: certificated, declined, cancelled,
     * expired or failed. Before that it answers <code>409</code> with code
     * <code>EnvelopeOpen</code>: cancel it first. The envelope is gone: it is no longer listed and
     * reads <code>404</code>, and a create retried with its <code>Idempotency-Key</code> no longer
     * answers it. Its documents stay as ordinary documents, with their certificates, downloads and
     * webhooks; <code>GET /v1/documents/{documentId}?expand=envelope_id</code> reads null for
     * them.</p>
     *
     * <p><strong>HTTP:</strong> <code>DELETE
     * /v1/accounts/{accountId}/envelopes/{envelopeId}</code>. <strong>Authentication:</strong>
     * Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>envelopeId</code> (path, required): The envelope ID.</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented
     * fields; optional fields may be absent or null. The SDK returns the <code>data</code>
     * value.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": []
     * }</pre>
     * <p>Documented HTTP statuses: 200 Envelope deleted; 401 Missing or invalid credentials; 403 An
     * OAuth app's token lacks <code>documents:write</code> (<code>InsufficientScope</code>). Also a
     * member deactivated in the workspace, a workspace scheduled for deletion, or an OAuth token of
     * another workspace; 404 The requested resource does not exist; 409 A document of the envelope
     * is still open (<code>EnvelopeOpen</code>); 500 Unexpected server error. {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the refusal code when the API
     * sends one. Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; 401/403
     * raise <code>AuthenticationException</code>, 429 raises <code>RateLimitException</code>, and
     * I/O failures raise <code>NetworkException</code>. Invalid local arguments raise
     * <code>ValidationException</code> before a request.</p>
     *
     * @param envelopeId envelope ID
     * @param accountId explicit workspace ID, or null for the default
     * @throws ValidationException if local arguments are invalid
     */
    public void delete(String envelopeId, String accountId) {
        String path = envelopePath(envelopeId, accountId);
        callVoid("Failed to delete envelope", () -> http.delete(path));
    }

    /** Uses the default account. See {@link delete(String, String)}.
     * @param envelopeId envelope ID
     */
    public void delete(String envelopeId) { delete(envelopeId, null); }

    /**
     * List envelope activities.
     *
     * <p>The envelope's trail: the activities of every document it has had, one taken out included
     * (not one deleted, whose own list answers 404), newest first (<code>sort=id</code> for oldest
     * first), each naming its document (<code>document_id</code>, <code>document_name</code>). Each
     * entry is otherwise a document activity, as <code>GET
     * /v1/documents/{documentId}/activities</code> answers it. Paged: 20 per page by default; the
     * <code>X-Pagination-Total-Count</code>, <code>X-Pagination-Page-Count</code>,
     * <code>X-Pagination-Current-Page</code> and <code>X-Pagination-Per-Page</code> headers
     * describe the full list, and a page past the end returns an empty <code>data</code>.</p>
     *
     * <p><strong>HTTP:</strong> <code>GET
     * /v1/accounts/{accountId}/envelopes/{envelopeId}/activities</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>envelopeId</code> (path, required): The envelope ID.</li>
     * <li><code>sort</code> (query, optional): <code>-id</code> (default, newest first) or
     * <code>id</code>.</li>
     * <li><code>page</code> (query, optional): Page number.</li>
     * <li><code>per-page</code> (query, optional): Records per page: 20 by default, at most 50; a
     * larger value answers 50 a page.</li>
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
     *       "id": 4,
     *       "event": "assignment_created",
     *       "message": "Assignment created by John Smith.",
     *       "payload": {},
     *       "origin": {
     *         "ip": "172.19.0.1",
     *         "user-agent": "user-agent_example"
     *       },
     *       "created_at": "2022-07-19T19:28:13Z",
     *       "document_id": "fe1c140cb49b79f940aab95fddd",
     *       "document_name": "Contrato.pdf"
     *     }
     *   ]
     * }</pre>
     * <p>Documented HTTP statuses: 200 The envelope's activities; 401 Missing or invalid
     * credentials; 403 An OAuth app's token lacks <code>documents:read</code>
     * (<code>InsufficientScope</code>). Also a member deactivated in the workspace, a workspace
     * scheduled for deletion, or an OAuth token of another workspace; 404 The requested resource
     * does not exist; 500 Unexpected server error. {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the refusal code when the API
     * sends one. Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; 401/403
     * raise <code>AuthenticationException</code>, 429 raises <code>RateLimitException</code>, and
     * I/O failures raise <code>NetworkException</code>. Invalid local arguments raise
     * <code>ValidationException</code> before a request.</p>
     *
     * @param envelopeId envelope ID
     * @param params pagination and sort id or -id
     * @param accountId explicit workspace ID, or null for the default
     * @return activity entries and pagination metadata
     * @throws ValidationException if local arguments are invalid
     */
    public PaginatedResult<DocumentActivity> activities(String envelopeId, ListParams params, String accountId) {
        String path = envelopePath(envelopeId, accountId) + "/activities";
        Map<String, Object> query = params != null ? params.toQueryParams() : Map.of();
        requireActivitySort(query);
        return callList("Failed to fetch envelope activities", () -> http.get(path, query), DocumentActivity.class);
    }

    /** Uses the default account. See {@link activities(String, ListParams, String)}.
     * @param envelopeId envelope ID
     * @param params pagination and sort id or -id
     * @return the unwrapped result
     */
    public PaginatedResult<DocumentActivity> activities(String envelopeId, ListParams params) { return activities(envelopeId, params, null); }

    /**
     * Download envelope artifacts.
     *
     * <p>One zip, named after the envelope, of the chosen artifact of every document of it, in
     * order. Each file is named after its document's position (<code>1 - contract.pdf</code>);
     * <code>bundle</code> gives each document a folder of its bundle's files (<code>1 -
     * contract/</code>). <code>certificated</code>, <code>certificate-page</code>,
     * <code>pades</code> and <code>bundle</code> include only the documents certified so far, and
     * <code>pades</code> only those that have one; <code>404</code> when no document has the
     * artifact. The artifacts are those of <code>GET
     * /v1/documents/{documentId}/download/{artifactName}</code>.</p>
     *
     * <p><strong>HTTP:</strong> <code>GET
     * /v1/accounts/{accountId}/envelopes/{envelopeId}/download/{artifactName}</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>envelopeId</code> (path, required): The envelope ID.</li>
     * <li><code>artifactName</code> (path, required): Artifact type.</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>application/zip</code>, raw bytes.</p>
     * <p>Documented HTTP statuses: 200 The zip; 401 Missing or invalid credentials; 403 An OAuth
     * app's token lacks <code>documents:read</code> (<code>InsufficientScope</code>). Also a member
     * deactivated in the workspace, a workspace scheduled for deletion, or an OAuth token of
     * another workspace; 404 The requested resource does not exist; 500 Unexpected server error.
     * {@link com.assinafy.sdk.exceptions.ApiException#getCode()} returns the refusal code when the
     * API sends one. Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>;
     * 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param envelopeId envelope ID
     * @param artifactName original, certificated, certificate-page, pades or bundle
     * @param accountId explicit workspace ID, or null for the default
     * @return ZIP archive bytes
     * @throws ValidationException if local arguments are invalid
     */
    public byte[] download(String envelopeId, String artifactName, String accountId) {
        String path = envelopePath(envelopeId, accountId);
        requireArtifactName(artifactName);
        return callBinary("Failed to download envelope", () -> http.getBinary(path + "/download/" + artifactName, "*/*"));
    }

    /** Uses the default account. See {@link download(String, String, String)}.
     * @param envelopeId envelope ID
     * @param artifactName original, certificated, certificate-page, pades or bundle
     * @return the unwrapped result
     */
    public byte[] download(String envelopeId, String artifactName) { return download(envelopeId, artifactName, null); }

    /**
     * Cancel envelope.
     *
     * <p>Cancels every document of the envelope that can still be cancelled, the way deleting a
     * pending document cancels it: the owner, its signers and its copy receivers are told. A
     * document already closed, one every signer has signed (its certification queued), or one being
     * certificated, is left as it is. A notice that fails doesn't stop the other documents. Safe to
     * repeat: a second call cancels nothing and answers each document's status.</p>
     *
     * <p><strong>HTTP:</strong> <code>PUT
     * /v1/accounts/{accountId}/envelopes/{envelopeId}/cancel</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>envelopeId</code> (path, required): The envelope ID.</li>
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
     *       "id": "615601fab04c0a3147bb1246",
     *       "status": "rejected_by_user",
     *       "cancelled": true
     *     }
     *   ]
     * }</pre>
     * <p>Documented HTTP statuses: 200 What happened to each document, in the envelope's order; 401
     * Missing or invalid credentials; 403 An OAuth app's token lacks <code>documents:write</code>
     * (<code>InsufficientScope</code>). Also a member deactivated in the workspace, a workspace
     * scheduled for deletion, or an OAuth token of another workspace; 404 The requested resource
     * does not exist; 500 Unexpected server error. {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the refusal code when the API
     * sends one. Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; 401/403
     * raise <code>AuthenticationException</code>, 429 raises <code>RateLimitException</code>, and
     * I/O failures raise <code>NetworkException</code>. Invalid local arguments raise
     * <code>ValidationException</code> before a request.</p>
     *
     * @param envelopeId envelope ID
     * @param accountId explicit workspace ID, or null for the default
     * @return what happened to each document, in the envelope's order
     * @throws ValidationException if local arguments are invalid
     */
    public List<EnvelopeCancellation> cancel(String envelopeId, String accountId) {
        String path = envelopePath(envelopeId, accountId) + "/cancel";
        return callList("Failed to cancel envelope", () -> http.put(path, null), EnvelopeCancellation.class).getData();
    }

    /** Uses the default account. See {@link cancel(String, String)}.
     * @param envelopeId envelope ID
     * @return the unwrapped result
     */
    public List<EnvelopeCancellation> cancel(String envelopeId) { return cancel(envelopeId, null); }

    /**
     * Remind envelope signer.
     *
     * <p>Reminds a signer of the whole envelope at once: one message, the envelope's invitation
     * sent again from their first link, listing the documents they still have to sign and, by
     * e-mail, those they already signed. Paid notification methods are charged once for it, for
     * each message that goes out. Each document they still have to sign records a
     * <code>signature_requested</code> event, as the invitation does.</p>
     *
     * <p><strong>HTTP:</strong> <code>PUT
     * /v1/accounts/{accountId}/envelopes/{envelopeId}/signers/{signerId}/resend</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>envelopeId</code> (path, required): The envelope ID.</li>
     * <li><code>signerId</code> (path, required): The signer ID.</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented
     * fields; optional fields may be absent or null. The SDK returns the <code>data</code>
     * value.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "is_sent": true,
     *     "envelope_id": "envelope_id_example",
     *     "signer_id": "signer_id_example"
     *   }
     * }</pre>
     * <p>Documented HTTP statuses: 200 Reminder result; 400 The signer has nothing left to sign in
     * the envelope: every document of theirs is signed, closed or past its deadline; their identity
     * check was declined or abandoned (they need a new signature request); the signer was
     * reminded less than 2 minutes ago, or is being reminded now, or the workspace already reminded
     * them 10 times in the 24 hours since the first of those reminders (one that may have gone out
     * counts; the signer asking for their link again doesn't; a reminder through any document of
     * the envelope counts); or the account lacks credits for the reminder; 401 Missing or invalid
     * credentials; 403 An OAuth app's token lacks <code>documents:write</code>
     * (<code>InsufficientScope</code>). Also a member deactivated in the workspace, a workspace
     * scheduled for deletion, or an OAuth token of another workspace; 404 The envelope was not
     * found, or the signer is not one of its signers; 409 The envelope is closed: every document of
     * it is signed, declined, cancelled, expired or failed (<code>EnvelopeClosed</code>); 500
     * Unexpected server error. {@link com.assinafy.sdk.exceptions.ApiException#getCode()} returns
     * the refusal code when the API sends one. Non-2xx HTTP or numeric envelope statuses raise
     * <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param envelopeId envelope ID
     * @param signerId signer to remind; sends one invitation for all pending documents
     * @param accountId explicit workspace ID, or null for the default
     * @return the reminder result
     * @throws ValidationException if local arguments are invalid
     */
    public EnvelopeResendResult resendNotification(String envelopeId, String signerId, String accountId) {
        String path = envelopePath(envelopeId, accountId) + "/signers/" + pathSegment(signerId, "Signer ID") + "/resend";
        return call("Failed to remind envelope signer", () -> http.put(path, null), EnvelopeResendResult.class);
    }

    /** Uses the default account. See {@link resendNotification(String, String, String)}.
     * @param envelopeId envelope ID
     * @param signerId signer to remind; sends one invitation for all pending documents
     * @return the unwrapped result
     */
    public EnvelopeResendResult resendNotification(String envelopeId, String signerId) { return resendNotification(envelopeId, signerId, null); }

    /**
     * Add a document to an envelope. It inherits the envelope's {@code require_signature_image},
     * {@code hide_signers} and {@code hide_signer_count} settings. An envelope that hides its
     * signers refuses a digital certificate signer. Digital certificate
     * signers are exempt from the signature image.
     *
     * <p>Add a document to an open envelope for some of its signers. The document is checked as on
     * creation: a <code>metadata_ready</code> document of the workspace with no assignment, signed
     * on its virtual page or, with <code>collect</code>, on the fields placed in
     * <code>entries</code>, with its own <code>expires_at</code> and
     * <code>copy_receiver_ids</code>. An envelope holds up to 20 documents, and 60 over its life,
     * ones taken out included: past that, adding answers <code>400</code> and sends nothing. It
     * charges only its digital-certificate signatures, the envelope having paid for its document
     * and its signers' notifications and identity checks when it was sent, and goes last in the
     * envelope's order; a signer whose identity check the envelope approved is verified on it too.
     * Each chosen signer is sent the envelope's invitation again, through the methods and with the
     * link of their first invitation, now listing the new document, even once the document that
     * invitation was sent from is taken out; the other signers hear nothing. The signers are the
     * envelope's own: no one new joins once it was sent. Needs the Envelopes feature on the
     * workspace's plan, as creating does. A refused request creates and charges nothing;
     * <code>errors</code> names every field at fault.</p>
     *
     * <p><strong>HTTP:</strong> <code>POST
     * /v1/accounts/{accountId}/envelopes/{envelopeId}/documents</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>envelopeId</code> (path, required): The envelope ID.</li>
     * </ul>
     * <p>Request body: <code>application/json</code>. Illustrative payload with the documented
     * fields; optional fields may be absent or null.</p>
     * <pre>{
     *   "id": "615601fab04c0a3147bb1246",
     *   "method": "virtual",
     *   "entries": [
     *     {
     *       "page_id": "page_id_example",
     *       "fields": [
     *         {
     *           "signer_id": "signer_id_example",
     *           "field_id": "field_id_example",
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
     *   "signer_ids": [
     *     "fa8c140cb49b79f940aab95fddd"
     *   ],
     *   "expires_at": "2026-12-31T23:59:59Z",
     *   "copy_receiver_ids": [
     *     "cr8c140cb49b79f940aab95fddd"
     *   ],
     *   "max_total_credits": 1.5
     * }</pre>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented
     * fields; optional fields may be absent or null. The SDK returns the <code>data</code>
     * value.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "resource": "envelope",
     *     "id": "1a2f3c4d5e6f708192a3b4c5d6e",
     *     "name": "Contrato de prestação de serviços",
     *     "message": "Segue o contrato e seus anexos.",
     *     "documents": [
     *       {
     *         "id": "615601fab04c0a3147bb1246",
     *         "position": 1,
     *         "name": "contrato.pdf",
     *         "status": "pending_signature",
     *         "artifacts": {
     *           "original": "https://api.assinafy.com.br/v1/documents/615601fab04c0a3147bb1246/download/original",
     *           "thumbnail": "https://api.assinafy.com.br/v1/documents/615601fab04c0a3147bb1246/thumbnail"
     *         },
     *         "signers": [
     *           {
     *             "id": "fa8c140cb49b79f940aab95fddd",
     *             "full_name": "Ana Souza",
     *             "email": "ana&#64;example.invalid",
     *             "whatsapp_phone_number": "+15555550123",
     *             "completed": false,
     *             "signed_at": "2026-11-06T14:30:00Z"
     *           }
     *         ]
     *       }
     *     ],
     *     "counts": {
     *       "certificated": 1,
     *       "pending_signature": 2
     *     },
     *     "signing_urls": [
     *       {
     *         "signer_id": "signer_id_example",
     *         "url": "https://api.assinafy.com.br/v1/sign/doc1?email=joe&#64;example.invalid",
     *         "embedded": false
     *       }
     *     ],
     *     "created_at": "2026-11-04T12:00:00Z"
     *   }
     * }</pre>
     * <p>Documented HTTP statuses: 200 The envelope with the document added; 400 Refused as sent;
     * nothing was created or charged. Each field at fault is an entry of <code>errors</code>:
     * <code>id</code> (missing, or a document that can't take the assignment: not found, not
     * <code>metadata_ready</code>, or already assigned); <code>method</code> (other than
     * <code>virtual</code> or <code>collect</code>); <code>entries</code> (missing for
     * <code>collect</code>, or not a list of pages with fields naming their
     * <code>signer_id</code>); <code>signer_ids</code> (missing, not a list of ids, listed twice,
     * not a signer of the envelope's documents, for <code>collect</code> not exactly the signers on
     * its fields, or a digital-certificate signer on a <code>collect</code> document or with
     * another signer); <code>expires_at</code> (not text, a number or null); a null
     * <code>field</code> when the envelope already has 20 documents or has had 60 in all, ones
     * taken out included, or would hold more than 2,000 fields (a virtual document's being one per
     * signer) or more than 100 copy receivers with this one. A page or field the assignment doesn't
     * find on a <code>collect</code> document, a balance too low, an <code>expires_at</code> or
     * <code>copy_receiver_ids</code> the assignment refuses, and a document another request
     * assigned or put back into processing meanwhile answer <code>400</code> with
     * <code>message</code> only, as on an assignment; 401 Missing or invalid credentials; 403 The
     * workspace's plan lacks the Envelopes feature, or a signer's method or embedded signing the
     * plan lacks (<code>PlanRestricted</code>); a free workspace exceeds three signers
     * (<code>FreePlanSignerLimit</code>); or an OAuth app's token lacks
     * <code>documents:write</code> (<code>InsufficientScope</code>). Also a member deactivated in
     * the workspace, a workspace scheduled for deletion, or an OAuth token of another workspace;
     * 404 The requested resource does not exist; 409 Every document of the envelope is closed
     * (<code>EnvelopeClosed</code>), or the document costs more than <code>max_total_credits</code>
     * on its own (<code>CreditCeilingExceeded</code>); 500 Unexpected server error. {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the refusal code when the API
     * sends one. Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; 401/403
     * raise <code>AuthenticationException</code>, 429 raises <code>RateLimitException</code>, and
     * I/O failures raise <code>NetworkException</code>. Invalid local arguments raise
     * <code>ValidationException</code> before a request.</p>
     *
     * @param envelopeId envelope ID
     * @param request document and existing envelope signer IDs
     * @param accountId explicit workspace ID, or null for the default
     * @return the envelope with the document added
     * @throws ValidationException if local arguments are invalid
     */
    public DocumentEnvelope addDocument(String envelopeId, EnvelopeDocumentRequest request, String accountId) {
        String path = envelopePath(envelopeId, accountId) + "/documents";
        Map<String, Object> body = documentPayload(request);
        if ("collect".equals(request.getMethod())) {
            SigningRules.validateEntries(request.getEntries(), new HashSet<>(request.getSignerIds()), false, Set.of());
        }
        SigningRules.validateCreditCeiling(request.getMaxTotalCredits());
        if (request.getMaxTotalCredits() != null) body.put("max_total_credits", request.getMaxTotalCredits());
        String json = serialise(body);
        return call("Failed to add envelope document", () -> http.post(path, json), DocumentEnvelope.class);
    }

    /** Uses the default account. See {@link addDocument(String, EnvelopeDocumentRequest, String)}.
     * @param envelopeId envelope ID
     * @param request document and existing envelope signer IDs
     * @return the unwrapped result
     */
    public DocumentEnvelope addDocument(String envelopeId, EnvelopeDocumentRequest request) { return addDocument(envelopeId, request, null); }

    /**
     * Take document out of envelope.
     *
     * <p>Take an open document out of the envelope: it is cancelled as cancelling the envelope
     * cancels it, its owner, signers and copy receivers told in a notice naming the envelope, and
     * it is no longer listed; the other documents carry on. Out of the envelope, <code>GET
     * /v1/documents/{documentId}?expand=envelope_id</code> reads null for it; a signer whose
     * invitation link was sent from it keeps reaching the envelope's other documents with that
     * link, so it can't be deleted on its own (<code>409</code> with code
     * <code>EnvelopeOpen</code>) until every document of the envelope is closed. A document that is
     * not in the envelope, or was taken out already, answers <code>404</code>.</p>
     *
     * <p><strong>HTTP:</strong> <code>DELETE
     * /v1/accounts/{accountId}/envelopes/{envelopeId}/documents/{documentId}</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>envelopeId</code> (path, required): The envelope ID.</li>
     * <li><code>documentId</code> (path, required): Document ID.</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented
     * fields; optional fields may be absent or null. The SDK returns the <code>data</code>
     * value.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "resource": "envelope",
     *     "id": "1a2f3c4d5e6f708192a3b4c5d6e",
     *     "name": "Contrato de prestação de serviços",
     *     "message": "Segue o contrato e seus anexos.",
     *     "documents": [
     *       {
     *         "id": "615601fab04c0a3147bb1246",
     *         "position": 1,
     *         "name": "contrato.pdf",
     *         "status": "pending_signature",
     *         "artifacts": {
     *           "original": "https://api.assinafy.com.br/v1/documents/615601fab04c0a3147bb1246/download/original",
     *           "thumbnail": "https://api.assinafy.com.br/v1/documents/615601fab04c0a3147bb1246/thumbnail"
     *         },
     *         "signers": [
     *           {
     *             "id": "fa8c140cb49b79f940aab95fddd",
     *             "full_name": "Ana Souza",
     *             "email": "ana&#64;example.invalid",
     *             "whatsapp_phone_number": "+15555550123",
     *             "completed": false,
     *             "signed_at": "2026-11-06T14:30:00Z"
     *           }
     *         ]
     *       }
     *     ],
     *     "counts": {
     *       "certificated": 1,
     *       "pending_signature": 2
     *     },
     *     "signing_urls": [
     *       {
     *         "signer_id": "signer_id_example",
     *         "url": "https://api.assinafy.com.br/v1/sign/doc1?email=joe&#64;example.invalid",
     *         "embedded": false
     *       }
     *     ],
     *     "created_at": "2026-11-04T12:00:00Z"
     *   }
     * }</pre>
     * <p>Documented HTTP statuses: 200 The envelope without the document; 401 Missing or invalid
     * credentials; 403 An OAuth app's token lacks <code>documents:write</code>
     * (<code>InsufficientScope</code>). Also a member deactivated in the workspace, a workspace
     * scheduled for deletion, or an OAuth token of another workspace; 404 The requested resource
     * does not exist; 409 The document is closed, signed by every signer (its certification queued)
     * or being certificated, and can no longer be cancelled (<code>DocumentClosed</code>); 500
     * Unexpected server error. {@link com.assinafy.sdk.exceptions.ApiException#getCode()} returns
     * the refusal code when the API sends one. Non-2xx HTTP or numeric envelope statuses raise
     * <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param envelopeId envelope ID
     * @param documentId open document to cancel and take out
     * @param accountId explicit workspace ID, or null for the default
     * @return the envelope without the document
     * @throws ValidationException if local arguments are invalid
     */
    public DocumentEnvelope removeDocument(String envelopeId, String documentId, String accountId) {
        String path = envelopePath(envelopeId, accountId) + "/documents/" + pathSegment(documentId, "Document ID");
        return call("Failed to remove envelope document", () -> http.delete(path), DocumentEnvelope.class);
    }

    /** Uses the default account. See {@link removeDocument(String, String, String)}.
     * @param envelopeId envelope ID
     * @param documentId open document to cancel and take out
     * @return the unwrapped result
     */
    public DocumentEnvelope removeDocument(String envelopeId, String documentId) { return removeDocument(envelopeId, documentId, null); }

    /**
     * Estimate envelope reminder cost.
     *
     * <p>What reminding a signer of the whole envelope would cost, sending and charging nothing.
     * The reminder is one message per notification method for all of the envelope's documents, so
     * it costs what one document's reminder costs, whatever the number of documents, at the
     * workspace's reminder prices: nothing by e-mail and the WhatsApp resend price by WhatsApp,
     * unless its plan prices them otherwise. Answers as a document's reminder estimate. It does not
     * check whether a reminder would be accepted now: the reminder itself refuses a closed envelope
     * (<code>409</code>), a signer with nothing left to sign, one whose identity check was
     * declined or abandoned, or one reminded too recently or
     * too often (<code>400</code>).</p>
     *
     * <p><strong>HTTP:</strong> <code>POST
     * /v1/accounts/{accountId}/envelopes/{envelopeId}/signers/{signerId}/estimate-resend-cost</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>envelopeId</code> (path, required): The envelope ID.</li>
     * <li><code>signerId</code> (path, required): The signer ID.</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented
     * fields; optional fields may be absent or null. The SDK returns the <code>data</code>
     * value.</p>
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
     * <p>Documented HTTP statuses: 200 Cost estimate; 401 Missing or invalid credentials; 403 An
     * OAuth app's token lacks <code>documents:write</code> (<code>InsufficientScope</code>). Also a
     * member deactivated in the workspace, a workspace scheduled for deletion, or an OAuth token of
     * another workspace; 404 The envelope was not found, or the signer is not one of its signers;
     * 500 Unexpected server error. {@link com.assinafy.sdk.exceptions.ApiException#getCode()}
     * returns the refusal code when the API sends one. Non-2xx HTTP or numeric envelope statuses
     * raise <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429
     * raises <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param envelopeId envelope ID
     * @param signerId signer ID
     * @param accountId explicit account ID, or null for default
     * @return the reminder cost and credit balance
     * @throws ValidationException if local arguments are invalid
     */
    public ResendCostEstimate estimateResendCost(String envelopeId, String signerId, String accountId) {
        String path = envelopePath(envelopeId, accountId) + "/signers/"
                + pathSegment(signerId, "Signer ID") + "/estimate-resend-cost";
        return call("Failed to estimate envelope reminder", () -> http.post(path, null), ResendCostEstimate.class);
    }

    /** Uses the default account. See {@link #estimateResendCost(String, String, String)}.
     * @param envelopeId envelope ID
     * @param signerId signer ID
     * @return reminder cost and balances
     */
    public ResendCostEstimate estimateResendCost(String envelopeId, String signerId) {
        return estimateResendCost(envelopeId, signerId, null);
    }


    private String envelopesPath(String account) {
        return "/accounts/" + pathSegment(accountId(account), "Account ID") + "/envelopes";
    }

    private String envelopePath(String envelopeId, String account) {
        return envelopesPath(account) + "/" + pathSegment(envelopeId, "Envelope ID");
    }

    static Map<String, Object> envelopePayload(CreateEnvelopeRequest request, boolean estimate) {
        if (request == null) throw new ValidationException("Envelope request is required");
        validateName(request.getName());
        if (request.getSigners() == null || request.getSigners().isEmpty() || request.getSigners().size() > 20
                || request.getDocuments() == null || request.getDocuments().isEmpty() || request.getDocuments().size() > 20) {
            throw new ValidationException("Envelopes require 1 to 20 signers and 1 to 20 documents");
        }
        Map<String, SignerReference> signers = new LinkedHashMap<>();
        for (SignerReference signer : request.getSigners()) {
            if (signer == null) throw new ValidationException("Signer is required");
            requireId(signer.getId(), "Signer ID");
            if (signers.putIfAbsent(signer.getId(), signer) != null) throw new ValidationException("Duplicate signer ID");
            SigningRules.validateCapacity(signer.getSignAs());
            if (signer.getStep() != null) throw new ValidationException("Envelope signers cannot have steps");
            SigningRules.validateDeliveryMethods(signer.getVerificationMethod(), signer.getNotificationMethods());
            SigningRules.validateEmbedded(signer.getEmbedded(), signer.getVerificationMethod());
        }
        Set<String> documentIds = new HashSet<>();
        Set<String> usedSigners = new HashSet<>();
        List<Map<String, Object>> documents = new ArrayList<>();
        int totalFields = 0;
        int totalCopyReceivers = 0;
        for (EnvelopeDocumentRequest document : request.getDocuments()) {
            Map<String, Object> payload = documentPayload(document);
            if (!estimate && document.getMaxTotalCredits() != null) {
                throw new ValidationException("Set maxTotalCredits on the envelope, not on its documents");
            }
            if (!documentIds.add(document.getId())) throw new ValidationException("Duplicate document ID");
            for (String signerId : document.getSignerIds()) {
                SignerReference signer = signers.get(signerId);
                if (signer == null) throw new ValidationException("Document signer must belong to the envelope");
                if ("DigitalCertificate".equals(signer.getVerificationMethod())
                        && ("collect".equals(document.getMethod()) || document.getSignerIds().size() != 1)) {
                    throw new ValidationException("Certificate signers require virtual documents with no other signers");
                }
                usedSigners.add(signerId);
            }
            totalFields += "collect".equals(document.getMethod())
                    ? SigningRules.validateEntries(document.getEntries(), new HashSet<>(document.getSignerIds()), false, Set.of())
                    : document.getSignerIds().size();
            totalCopyReceivers += document.getCopyReceiverIds() == null ? 0 : document.getCopyReceiverIds().size();
            documents.add(payload);
        }
        if (!usedSigners.equals(signers.keySet())) throw new ValidationException("Every envelope signer must be on a document");
        if (totalFields > 2000 || totalCopyReceivers > 100) {
            throw new ValidationException("Envelope exceeds 2000 fields or 100 copy receivers");
        }
        SigningRules.validateReminder(request.getReminder());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", request.getName());
        body.put("signers", request.getSigners());
        body.put("documents", documents);
        if (request.getRequireSignatureImage() != null) {
            body.put("require_signature_image", request.getRequireSignatureImage());
        }
        if (request.getAllowHandoff() != null) body.put("allow_handoff", request.getAllowHandoff());
        SigningRules.putHiddenSigners(body, request.getHideSigners(), request.getHideSignerCount(),
                request.getSigners().stream().map(SignerReference::getVerificationMethod));
        if (request.getMessage() != null) body.put("message", request.getMessage());
        if (request.getReminder() != null) body.put("reminder", request.getReminder());
        if (!estimate) {
            SigningRules.validateCreditCeiling(request.getMaxTotalCredits());
            if (request.getMaxTotalCredits() != null) body.put("max_total_credits", request.getMaxTotalCredits());
        }
        return body;
    }

    private static Map<String, Object> documentPayload(EnvelopeDocumentRequest request) {
        if (request == null) throw new ValidationException("Envelope document is required");
        requireId(request.getId(), "Document ID");
        requireUniqueIds(request.getSignerIds(), "Signer IDs", false);
        SigningRules.validateMethod(request.getMethod());
        requireExpiration(request.getExpiresAt());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", request.getId());
        body.put("signer_ids", request.getSignerIds());
        body.put("method", request.getMethod() == null ? "virtual" : request.getMethod());
        if (request.getEntries() != null) body.put("entries", request.getEntries());
        if (request.getExpiresAt() != null) body.put("expires_at", request.getExpiresAt());
        if (request.getCopyReceiverIds() != null) {
            requireUniqueIds(request.getCopyReceiverIds(), "Copy receiver IDs", true);
            if (request.getCopyReceiverIds().size() > 100) throw new ValidationException("Too many copy receivers");
            body.put("copy_receiver_ids", request.getCopyReceiverIds());
        }
        return body;
    }

    private static void validateName(Object value) {
        if (!(value instanceof String name)) throw new ValidationException("Envelope name must be text");
        requireText(name, "Envelope name", 255);
        if (name.contains("<")) throw new ValidationException("Envelope name must not contain a less-than sign");
    }
}
