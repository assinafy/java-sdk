package com.assinafy.sdk.resources;

import com.assinafy.sdk.Logger;
import com.assinafy.sdk.exceptions.ValidationException;
import com.assinafy.sdk.http.ApiHttpClient;
import com.assinafy.sdk.models.PaginatedResult;
import com.assinafy.sdk.models.ScheduledSend;
import com.assinafy.sdk.request.CreateAssignmentRequest;
import com.assinafy.sdk.request.CreateEnvelopeRequest;
import com.assinafy.sdk.request.ListParams;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/** Deferred assignments and envelopes. All routes require documents:write for OAuth, including listing.
 * Scheduling does not charge; the API revalidates and charges at send time.
 * Mutations have no idempotency key and must not be replayed after an uncertain response.
 */
public class ScheduledSendResource extends BaseResource {
    /** Creates scheduled-send operations.
     * @param http transport
     * @param defaultAccountId default workspace ID
     * @param logger optional logger
     */
    public ScheduledSendResource(ApiHttpClient http, String defaultAccountId, Logger logger) {
        super(http, defaultAccountId, logger);
    }

    /** Creates scheduled-send operations without a logger.
     * @param http transport
     * @param defaultAccountId default workspace ID
     */
    public ScheduledSendResource(ApiHttpClient http, String defaultAccountId) { super(http, defaultAccountId); }

    /**
     * Schedule an assignment. The optional {@code require_scroll_to_end},
     * {@code require_signature_image}, {@code hide_signers} and {@code hide_signer_count} flags apply at execution. Each contact may sign in two capacities as on direct creation.
     * The same {@code approvers} and {@code allow_handoff} rules apply as in
     * {@link AssignmentResource#create(String, CreateAssignmentRequest)}.
     *
     * <p>Keeps a <strong>Create assignment</strong> request and makes it at <code>send_at</code>,
     * as the member who scheduled it, through the same checks and charges as <strong>Create
     * assignment</strong> then. Nothing is sent or charged now, and nothing changes for the
     * document: it can still be sent at once, and the scheduled send then fails when it goes. A
     * document takes one pending scheduled send at a time, counting one being sent. The request is
     * checked now as <strong>Estimate assignment cost</strong> checks it (the method, each signer's
     * methods, the plan's features), and each signer named must be a contact of the workspace; the
     * balance is checked when it is sent. A job checks every five minutes and makes the sends that
     * are due. On a free plan whose daily signer email limit has no room for its invitations then,
     * it is not failed: it stays <code>pending</code> with <code>next_attempt_at</code> set to when
     * the room is there, the workspace's other due sends waiting behind it in <code>send_at</code>
     * order, for up to 7 days after <code>send_at</code>, after which it fails. Any other send that
     * can't be made then becomes <code>failed</code> with the reason, nothing is charged, and the
     * member who scheduled it is e-mailed; if that member has left the workspace, it is not made as
     * anyone else: it fails and the workspace's active owners are e-mailed. <strong>List scheduled
     * sends</strong>, <strong>Cancel a scheduled send</strong> and <strong>Send a scheduled send
     * now</strong> follow it. Free workspaces can schedule assignments for up to three signers
     * (<code>403 FreePlanSignerLimit</code>).</p>
     *
     * <p><strong>HTTP:</strong> <code>POST /v1/documents/{documentId}/scheduled-sends</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>documentId</code> (path, required): Document ID.</li>
     * </ul>
     * <p>Request body: <code>application/json</code>. Illustrative payload with the documented
     * fields; optional fields may be absent or null.</p>
     * <pre>{
     *   "send_at": "2026-12-01T12:00:00Z",
     *   "method": "virtual",
     *   "approvers": [{"id": "reviewer-id"}],
     *   "allow_handoff": true,
     *   "signers": [
     *     {
     *       "id": "615605f50e968054a5b7c9b8",
     *       "verification_method": "Email",
     *       "notification_methods": [
     *         "Email"
     *       ],
     *       "sign_as": "Witness"
     *     }
     *   ],
     *   "message": "Please sign",
     *   "expires_at": "2026-12-08T12:00:00Z",
     *   "copy_receiver_ids": [],
     *   "max_total_credits": 1,
     *   "require_scroll_to_end": true,
     *   "require_signature_image": true,
     *   "hide_signers": true,
     *   "hide_signer_count": false,
     *   "reminder": "weekly"
     * }</pre>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented
     * fields; optional fields may be absent or null. The SDK returns the <code>data</code>
     * value.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "resource": "scheduled_send",
     *     "id": "64f1a2b3c4d5e6f708192a3b",
     *     "type": "assignment",
     *     "document_ids": [
     *       "615601fab04c0a3147bb1246"
     *     ],
     *     "status": "pending",
     *     "send_at": "2026-11-20T12:00:00Z",
     *     "next_attempt_at": null,
     *     "assignment_id": null,
     *     "envelope_id": null,
     *     "failure_reason": null,
     *     "created_at": "2026-11-14T18:00:00Z",
     *     "processed_at": null
     *   }
     * }</pre>
     * <p>Documented HTTP statuses: 200 The scheduled send; 400 <code>send_at</code> missing,
     * unreadable, less than an hour or more than 90 days ahead; an <code>expires_at</code> less
     * than two hours after it; the document already has an assignment, or a scheduled send pending
     * or being sent; or the request refused as <strong>Estimate assignment cost</strong> refuses
     * it; 401 Missing or invalid credentials; 403 The free workspace exceeds three signers
     * (<code>FreePlanSignerLimit</code>), the plan lacks a verification or notification method sent
     * or automatic reminders are unavailable (<code>PlanRestricted</code>), or an OAuth app's token
     * lacks <code>documents:write</code>
     * (<code>InsufficientScope</code>); also a deactivated membership or a role; 404 The document
     * is not in the workspace, or a signer named is not a contact of it; 500 Unexpected server
     * error. {@link com.assinafy.sdk.exceptions.ApiException#getCode()} returns the refusal code
     * when the API sends one. Non-2xx HTTP or numeric envelope statuses raise
     * <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param documentId unassigned document ID
     * @param request assignment with explicit signers. Collect entries use the same shape as
     *     AssignmentResource.create
     * @param sendAt send instant, one hour to 90 days ahead; use Instant.ofEpochSecond for Unix
     *     seconds
     * @return the scheduled send, pending
     * @throws ValidationException if local arguments are invalid
     */
    public ScheduledSend createAssignment(String documentId, CreateAssignmentRequest request, Instant sendAt) {
        String path = "/documents/" + pathSegment(documentId, "Document ID") + "/scheduled-sends";
        validateSendAt(sendAt);
        Map<String, Object> body = AssignmentResource.buildAssignmentPayload(request, false);
        if (!body.containsKey("signers")) throw new ValidationException("Scheduled sends require explicit signers");
        validateDeadline(request.getExpiresAt(), sendAt);
        body.put("send_at", sendAt.toString());
        String json = serialise(body);
        return call("Failed to schedule assignment", () -> http.post(path, json), ScheduledSend.class);
    }

    /**
     * Schedule an envelope. {@code allow_handoff}, {@code require_signature_image},
     * {@code hide_signers} and {@code hide_signer_count} apply to the whole envelope at execution.
     *
     * <p>Keeps a <strong>Create envelope</strong> request and makes it at <code>send_at</code>, as
     * the member who scheduled it, through the same checks and charges as <strong>Create
     * envelope</strong> then. Nothing is created, sent or charged now, and nothing changes for its
     * documents: each can still be sent at once, and the scheduled send then fails when it goes. A
     * document takes one pending scheduled send at a time, counting one being sent. The request is
     * checked now as <strong>Estimate envelope cost</strong> checks it (<code>403
     * PlanRestricted</code> without the Envelopes feature, <code>403 FreePlanSignerLimit</code>
     * above three signers on free plans, <code>400</code> with <code>errors</code> on the same
     * fields); the balance is checked when it is sent. A job checks every five minutes and makes
     * the sends that are due; failures go as for <strong>Schedule an assignment</strong>:
     * <code>failed</code> with the reason, nothing charged, the member who scheduled it e-mailed,
     * or the workspace's active owners if that member has left. An <code>Idempotency-Key</code> is
     * not read here: each call keeps one send. An assignment is scheduled on its document
     * (<strong>Schedule an assignment</strong>).</p>
     *
     * <p><strong>HTTP:</strong> <code>POST /v1/accounts/{accountId}/scheduled-sends</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * </ul>
     * <p>Request body: <code>application/json</code>. Illustrative payload with the documented
     * fields; optional fields may be absent or null.</p>
     * <pre>{
     *   "send_at": "2026-12-01T12:00:00Z",
     *   "name": "Agreement",
     *   "allow_handoff": false,
     *   "message": "Please sign",
     *   "signers": [
     *     {
     *       "sign_as": "Witness",
     *       "id": "615605f50e968054a5b7c9b8",
     *       "verification_method": "Email",
     *       "notification_methods": [
     *         "Email"
     *       ]
     *     }
     *   ],
     *   "documents": [
     *     {
     *       "id": "615601fab04c0a3147bb1246",
     *       "method": "virtual",
     *       "signer_ids": [
     *         "615605f50e968054a5b7c9b8"
     *       ],
     *       "expires_at": "2026-12-08T12:00:00Z",
     *       "copy_receiver_ids": []
     *     }
     *   ],
     *   "max_total_credits": 1,
     *   "require_signature_image": true,
     *   "hide_signers": true,
     *   "hide_signer_count": false,
     *   "reminder": "weekly"
     * }</pre>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented
     * fields; optional fields may be absent or null. The SDK returns the <code>data</code>
     * value.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "resource": "scheduled_send",
     *     "id": "64f1a2b3c4d5e6f708192a3b",
     *     "type": "envelope",
     *     "document_ids": [
     *       "615601fab04c0a3147bb1246"
     *     ],
     *     "status": "pending",
     *     "send_at": "2026-11-20T12:00:00Z",
     *     "next_attempt_at": null,
     *     "assignment_id": null,
     *     "envelope_id": null,
     *     "failure_reason": null,
     *     "created_at": "2026-11-14T18:00:00Z",
     *     "processed_at": null
     *   }
     * }</pre>
     * <p>Documented HTTP statuses: 200 The scheduled send; 400 <code>send_at</code> missing,
     * unreadable, less than an hour or more than 90 days ahead; a document's
     * <code>expires_at</code> less than two hours after it; a document already assigned or in a
     * scheduled send pending or being sent; or the request refused as <strong>Estimate envelope
     * cost</strong> refuses it, in <code>errors</code>; 401 Missing or invalid credentials; 403 The
     * workspace's plan lacks the Envelopes feature, automatic reminders, a signer's method or
     * embedded signing (<code>PlanRestricted</code>); a free workspace exceeds three signers
     * (<code>FreePlanSignerLimit</code>); or an OAuth app's token lacks
     * <code>documents:write</code> (<code>InsufficientScope</code>). Also a member deactivated in
     * the workspace, a workspace scheduled for deletion, or an OAuth token of another workspace;
     * 404 The requested resource does not exist; 500 Unexpected server error. {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the refusal code when the API
     * sends one. Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; 401/403
     * raise <code>AuthenticationException</code>, 429 raises <code>RateLimitException</code>, and
     * I/O failures raise <code>NetworkException</code>. Invalid local arguments raise
     * <code>ValidationException</code> before a request.</p>
     *
     * @param request ordinary envelope request, including any credit ceiling
     * @param sendAt send instant, one hour to 90 days ahead; use Instant.ofEpochSecond for Unix
     *     seconds
     * @param accountId explicit workspace ID, or null for default
     * @return the scheduled send, pending
     * @throws ValidationException if local arguments are invalid
     */
    public ScheduledSend createEnvelope(CreateEnvelopeRequest request, Instant sendAt, String accountId) {
        String path = sendsPath(accountId);
        validateSendAt(sendAt);
        Map<String, Object> body = EnvelopeResource.envelopePayload(request, false);
        for (var document : request.getDocuments()) validateDeadline(document.getExpiresAt(), sendAt);
        body.put("send_at", sendAt.toString());
        String json = serialise(body);
        return call("Failed to schedule envelope", () -> http.post(path, json), ScheduledSend.class);
    }

    /** Uses the default account. See {@link #createEnvelope(CreateEnvelopeRequest, Instant, String)}.
     * @param request envelope request
     * @param sendAt instant one hour to 90 days ahead
     * @return scheduled envelope state
     */
    public ScheduledSend createEnvelope(CreateEnvelopeRequest request, Instant sendAt) {
        return createEnvelope(request, sendAt, null);
    }

    /**
     * List scheduled sends.
     *
     * <p>The workspace's scheduled sends, assignments and envelopes, newest first, whatever their
     * status. Paged: 20 per page by default; the <code>X-Pagination-Total-Count</code>,
     * <code>X-Pagination-Page-Count</code>, <code>X-Pagination-Current-Page</code> and
     * <code>X-Pagination-Per-Page</code> headers describe the full list. An OAuth app needs
     * <code>documents:write</code> here, not only <code>documents:read</code>: a failed send's
     * <code>failure_reason</code> can say the workspace's balance ran out or a member left, which
     * an app learns only from a request it can make.</p>
     *
     * <p><strong>HTTP:</strong> <code>GET /v1/accounts/{accountId}/scheduled-sends</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>page</code> (query, optional): Page number.</li>
     * <li><code>per-page</code> (query, optional): Records per page: 20 by default, at most 50; a
     * larger value answers 50 a page.</li>
     * <li><code>document_id</code> (query, optional): Only the sends of this document.</li>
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
     *       "resource": "scheduled_send",
     *       "id": "64f1a2b3c4d5e6f708192a3b",
     *       "type": "assignment",
     *       "document_ids": [
     *         "615601fab04c0a3147bb1246"
     *       ],
     *       "status": "pending",
     *       "send_at": "2026-11-20T12:00:00Z",
     *       "next_attempt_at": null,
     *       "assignment_id": null,
     *       "envelope_id": null,
     *       "failure_reason": null,
     *       "created_at": "2026-11-14T18:00:00Z",
     *       "processed_at": null
     *     }
     *   ]
     * }</pre>
     * <p>Documented HTTP statuses: 200 The workspace's scheduled sends; 400
     * <code>document_id</code> not text; 401 Missing or invalid credentials; 403 An OAuth app's
     * token lacks <code>documents:write</code> (<code>InsufficientScope</code>). Also a member
     * deactivated in the workspace, a workspace scheduled for deletion, or an OAuth token of
     * another workspace; 404 The requested resource does not exist; 500 Unexpected server error.
     * {@link com.assinafy.sdk.exceptions.ApiException#getCode()} returns the refusal code when the
     * API sends one. Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>;
     * 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param params optional pagination; per-page is 20 by default, at most 50; a larger value
     *     returns 50
     * @param documentId optional filter for sends containing this document
     * @param accountId explicit workspace ID, or null for default
     * @return scheduled sends and pagination metadata
     * @throws ValidationException if local arguments are invalid
     */
    public PaginatedResult<ScheduledSend> list(ListParams params, String documentId, String accountId) {
        String path = sendsPath(accountId);
        Map<String, Object> query = new HashMap<>(params == null ? Map.of() : params.toQueryParams());
        if (documentId != null) query.put("document_id", requireId(documentId, "Document ID"));
        return callList("Failed to list scheduled sends", () -> http.get(path, query), ScheduledSend.class);
    }

    /** Uses the default account. See {@link #list(ListParams, String, String)}.
     * @param params optional pagination
     * @param documentId optional document filter
     * @return scheduled sends and pagination
     */
    public PaginatedResult<ScheduledSend> list(ListParams params, String documentId) { return list(params, documentId, null); }

    /** Lists the first page in the default account. See {@link #list(ListParams, String, String)}.
     * @return scheduled sends and pagination
     */
    public PaginatedResult<ScheduledSend> list() { return list(null, null, null); }

    /**
     * Cancel a scheduled send.
     *
     * <p>Cancels a <code>pending</code> scheduled send; nothing is sent or charged. A send already
     * being sent, sent, failed or cancelled answers <code>409</code>.</p>
     *
     * <p><strong>HTTP:</strong> <code>PUT
     * /v1/accounts/{accountId}/scheduled-sends/{scheduledSendId}/cancel</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>scheduledSendId</code> (path, required): The scheduled send ID.</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented
     * fields; optional fields may be absent or null. The SDK returns the <code>data</code>
     * value.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "resource": "scheduled_send",
     *     "id": "64f1a2b3c4d5e6f708192a3b",
     *     "type": "assignment",
     *     "document_ids": [
     *       "615601fab04c0a3147bb1246"
     *     ],
     *     "status": "cancelled",
     *     "send_at": "2026-11-20T12:00:00Z",
     *     "next_attempt_at": null,
     *     "assignment_id": null,
     *     "envelope_id": null,
     *     "failure_reason": null,
     *     "created_at": "2026-11-14T18:00:00Z",
     *     "processed_at": "2026-11-15T09:00:00Z"
     *   }
     * }</pre>
     * <p>Documented HTTP statuses: 200 The cancelled scheduled send; 401 Missing or invalid
     * credentials; 403 An OAuth app's token lacks <code>documents:write</code>
     * (<code>InsufficientScope</code>). Also a member deactivated in the workspace, a workspace
     * scheduled for deletion, or an OAuth token of another workspace; 404 The workspace does not
     * exist, or the scheduled send is not the workspace's; 409 Only a <code>pending</code>
     * scheduled send can be cancelled; 500 Unexpected server error. {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the refusal code when the API
     * sends one. Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; 401/403
     * raise <code>AuthenticationException</code>, 429 raises <code>RateLimitException</code>, and
     * I/O failures raise <code>NetworkException</code>. Invalid local arguments raise
     * <code>ValidationException</code> before a request.</p>
     *
     * @param scheduledSendId pending scheduled-send ID
     * @param accountId explicit workspace ID, or null for default
     * @return the cancelled scheduled send
     * @throws ValidationException if local arguments are invalid
     */
    public ScheduledSend cancel(String scheduledSendId, String accountId) {
        String path = sendsPath(accountId) + "/" + pathSegment(scheduledSendId, "Scheduled send ID") + "/cancel";
        return call("Failed to cancel scheduled send", () -> http.put(path, null), ScheduledSend.class);
    }

    /** Uses the default account. See {@link #cancel(String, String)}.
     * @param scheduledSendId pending scheduled-send ID
     * @return scheduled-send state
     */
    public ScheduledSend cancel(String scheduledSendId) { return cancel(scheduledSendId, null); }

    /**
     * Send a scheduled send now.
     *
     * <p>Makes a <code>pending</code> scheduled send's request now rather than at
     * <code>send_at</code>: as <strong>Create assignment</strong> or <strong>Create
     * envelope</strong> would make it then, as the member who scheduled it, with the same checks
     * and charges. A refusal answers as that route would answer the member who scheduled it: no
     * documents or credits left, a signer removed, the document already sent, the plan without
     * Envelopes, a <code>max_total_credits</code> below the cost now (<code>409</code>
     * <code>CreditCeilingExceeded</code>), the free plan's daily signer email limit with no room
     * now (<code>429</code> <code>FreePlanEmailLimit</code>, with <code>Retry-After</code>), that
     * member gone from the workspace (<code>400</code>) or the workspace's deletion pending
     * (<code>403</code>); the send then stays <code>pending</code>, to go at <code>send_at</code>
     * unless cancelled, and no one is e-mailed. A send already being sent, sent, failed or
     * cancelled answers <code>409</code>.</p>
     *
     * <p><strong>HTTP:</strong> <code>PUT
     * /v1/accounts/{accountId}/scheduled-sends/{scheduledSendId}/send</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>scheduledSendId</code> (path, required): The scheduled send ID.</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented
     * fields; optional fields may be absent or null. The SDK returns the <code>data</code>
     * value.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "resource": "scheduled_send",
     *     "id": "64f1a2b3c4d5e6f708192a3b",
     *     "type": "assignment",
     *     "document_ids": [
     *       "615601fab04c0a3147bb1246"
     *     ],
     *     "status": "sent",
     *     "send_at": "2026-11-20T12:00:00Z",
     *     "next_attempt_at": null,
     *     "assignment_id": "615606ef81d199996981dbce",
     *     "envelope_id": null,
     *     "failure_reason": null,
     *     "created_at": "2026-11-14T18:00:00Z",
     *     "processed_at": "2026-11-15T09:00:00Z"
     *   }
     * }</pre>
     * <p>Documented HTTP statuses: 200 The scheduled send, <code>sent</code>, with the assignment
     * or envelope it created; 400 The request refused as <strong>Create assignment</strong> or
     * <strong>Create envelope</strong> refuses it, or the member who scheduled it has left the
     * workspace. The send stays <code>pending</code>; 401 Missing or invalid credentials; 403 The
     * workspace's plan lacks a feature the request uses (<code>PlanRestricted</code>), the free
     * workspace exceeds three signers (<code>FreePlanSignerLimit</code>), or an OAuth app's token
     * lacks <code>documents:write</code> (<code>InsufficientScope</code>); also a deactivated
     * membership, a role, or the workspace's deletion pending. The send stays <code>pending</code>;
     * 404 The workspace does not exist, or the scheduled send is not the workspace's; or the
     * document an assignment sends no longer exists (<code>Document not found.</code>), and the
     * send stays <code>pending</code>; 409 Only a <code>pending</code> scheduled send can be sent
     * now; or the request's <code>max_total_credits</code> is below what it costs now
     * (<code>CreditCeilingExceeded</code>, nothing charged), and the send stays
     * <code>pending</code>; 429 The free plan's daily signer email limit has no room for its
     * invitations now (<code>FreePlanEmailLimit</code>); <code>Retry-After</code> gives the seconds
     * until it has. Nothing is charged and the send stays <code>pending</code>; 500 Unexpected
     * server error. {@link com.assinafy.sdk.exceptions.ApiException#getCode()} returns the refusal
     * code when the API sends one. Non-2xx HTTP or numeric envelope statuses raise
     * <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param scheduledSendId pending scheduled-send ID
     * @param accountId explicit workspace ID, or null for default
     * @return the scheduled send, sent, with the assignment or envelope it created
     * @throws ValidationException if local arguments are invalid
     */
    public ScheduledSend sendNow(String scheduledSendId, String accountId) {
        String path = sendsPath(accountId) + "/" + pathSegment(scheduledSendId, "Scheduled send ID") + "/send";
        return call("Failed to send scheduled send now", () -> http.put(path, null), ScheduledSend.class);
    }

    /** Uses the default account. See {@link #sendNow(String, String)}.
     * @param scheduledSendId pending scheduled-send ID
     * @return scheduled-send state
     */
    public ScheduledSend sendNow(String scheduledSendId) { return sendNow(scheduledSendId, null); }

    private String sendsPath(String accountId) {
        return "/accounts/" + pathSegment(accountId(accountId), "Account ID") + "/scheduled-sends";
    }

    private static void validateSendAt(Instant sendAt) {
        Instant now = Instant.now();
        if (sendAt == null || sendAt.isBefore(now.plusSeconds(3600)) || sendAt.isAfter(now.plusSeconds(90 * 86400L))) {
            throw new ValidationException("Send time must be one hour to 90 days ahead");
        }
    }

    private static void validateDeadline(String expiresAt, Instant sendAt) {
        if (expiresAt != null && parseExpiration(expiresAt).isBefore(sendAt.plusSeconds(7200))) {
            throw new ValidationException("Expiration must be at least two hours after send time");
        }
    }
}
