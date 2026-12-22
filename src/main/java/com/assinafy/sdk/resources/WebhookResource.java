package com.assinafy.sdk.resources;

import com.assinafy.sdk.models.WebhookEndpointSecret;

import com.assinafy.sdk.Logger;
import com.assinafy.sdk.exceptions.ValidationException;
import com.assinafy.sdk.http.ApiHttpClient;
import com.assinafy.sdk.models.PaginatedResult;
import com.assinafy.sdk.models.WebhookDispatch;
import com.assinafy.sdk.models.WebhookEndpoint;
import com.assinafy.sdk.models.WebhookEventTypeInfo;
import com.assinafy.sdk.models.WebhookSubscription;
import com.assinafy.sdk.request.ListParams;
import com.assinafy.sdk.request.RegisterWebhookRequest;
import com.assinafy.sdk.request.WebhookEndpointRequest;

import java.net.URI;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Manages webhook endpoints, their signing secrets, event types, delivery history, and retries.
 *
 * <p>An account has 1 webhook endpoint, or up to 3 on paid plans. The endpoint operations manage
 * each one; {@link #register(RegisterWebhookRequest)}, {@link #get()} and {@link #inactivate()} act
 * on the account's oldest endpoint. Signed deliveries are verified with
 * {@link com.assinafy.sdk.util.WebhookSignature}.</p>
 */
public class WebhookResource extends BaseResource {

    private static final List<String> DEFAULT_EVENTS = List.of(
            "document_ready",
            "document_prepared",
            "signer_signed_document",
            "signer_rejected_document",
            "document_processing_failed"
    );

    /**
     * Create webhook operations bound to a default account and logger.
     *
     * @param http HTTP transport
     * @param defaultAccountId default account ID
     * @param logger diagnostic logger
     */
    public WebhookResource(ApiHttpClient http, String defaultAccountId, Logger logger) {
        super(http, defaultAccountId, logger);
    }

    /**
     * Create webhook operations bound to a default account.
     *
     * @param http HTTP transport
     * @param defaultAccountId default account ID
     */
    public WebhookResource(ApiHttpClient http, String defaultAccountId) {
        super(http, defaultAccountId);
    }

    /**
     * Create webhook operations without a default account.
     *
     * @param http HTTP transport
     */
    public WebhookResource(ApiHttpClient http) {
        super(http);
    }

    /**
     * Create or update the account's oldest webhook endpoint
     * ({@code PUT /accounts/{accountId}/webhooks/subscriptions}). Use
     * {@link #createEndpoint(WebhookEndpointRequest)} for additional endpoints or signed deliveries. {@code url} and {@code email} are
     * required. Convenience defaults are applied: when {@code events} is null/empty the SDK
     * subscribes to {@code document_ready}, {@code document_prepared},
     * {@code signer_signed_document}, {@code signer_rejected_document} and
     * {@code document_processing_failed}; when {@code isActive} is null it defaults to
     * {@code true}. Pass explicit values to override either default.
     *
     * <p>Wire contract, payloads and failures: {@link #register(RegisterWebhookRequest, String)}.</p>
     *
     * @param request subscription URL, email, events, and active state
     * @return the created or updated subscription
     */
    public WebhookSubscription register(RegisterWebhookRequest request) {
        return register(request, null);
    }

    /**
     * Create or update a subscription for an explicit or default account.
     *
     * <p><strong>HTTP:</strong> <code>PUT /v1/accounts/{accountId}/webhooks/subscriptions</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * </ul>
     * <p>Request body: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "events": [
     *     "events_example"
     *   ],
     *   "is_active": true,
     *   "url": "https://example.invalid/webhooks/assinafy",
     *   "email": "email@example.invalid"
     * }</pre>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "events": [
     *       "events_example"
     *     ],
     *     "is_active": true,
     *     "url": null,
     *     "email": null,
     *     "updated_at": null
     *   }
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses:</p><ul>
     * <li>200: The updated subscription.</li>
     * <li>400: One or more fields failed validation.</li>
     * <li>401: Missing or invalid credentials.</li>
     * <li>404: Workspace not found.</li>
     * <li>500: Unexpected server error.</li>
     * </ul>
     * <p>Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the machine-readable code when
     * the API sends one. 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param request subscription URL, email, events, and active state
     * @param accountId explicit account ID, or {@code null} for the default
     * @return the created or updated subscription
     */
    public WebhookSubscription register(RegisterWebhookRequest request, String accountId) {
        if (request == null) throw new ValidationException("Webhook request is required");
        requireWebhookUrl(request.getUrl());
        requireEmail(request.getEmail());
        String id = pathSegment(accountId(accountId), "Account ID");
        Map<String, Object> body = new HashMap<>();
        body.put("url", request.getUrl());
        body.put("email", request.getEmail());
        body.put("events", (request.getEvents() != null && !request.getEvents().isEmpty()) ? request.getEvents() : DEFAULT_EVENTS);
        body.put("is_active", request.getIsActive() != null ? request.getIsActive() : true);
        logInfo("Registering webhook", Map.of());
        String json = serialise(body);
        return call("Failed to register webhook", () -> http.put("/accounts/" + id + "/webhooks/subscriptions", json), WebhookSubscription.class);
    }

    /**
     * Fetch the default account's subscription.
     *
     * <p>Wire contract, payloads and failures: {@link #get(String)}.</p>
     *
     * @return the subscription, or {@code null} when no subscription exists
     */
    public WebhookSubscription get() {
        return get(null);
    }

    /**
     * Fetch an account subscription ({@code GET /accounts/{id}/webhooks/subscriptions}).
     *
     * <p><strong>HTTP:</strong> <code>GET /v1/accounts/{accountId}/webhooks/subscriptions</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "events": [
     *       "events_example"
     *     ],
     *     "is_active": true,
     *     "url": null,
     *     "email": null,
     *     "updated_at": null
     *   }
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses:</p><ul>
     * <li>200: The subscription.</li>
     * <li>401: Missing or invalid credentials.</li>
     * <li>404: Workspace not found.</li>
     * <li>500: Unexpected server error.</li>
     * </ul>
     * <p>Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the machine-readable code when
     * the API sends one. 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param accountId explicit account ID, or {@code null} for the default
     * @return the subscription, or {@code null} when no subscription exists
     */
    public WebhookSubscription get(String accountId) {
        String id = pathSegment(accountId(accountId), "Account ID");
        return callOptional("Failed to fetch webhook subscription", () -> http.get("/accounts/" + id + "/webhooks/subscriptions"), WebhookSubscription.class);
    }

    /**
     * Inactivate the default account's subscription without deleting it.
     *
     * <p>Wire contract, payloads and failures: {@link #inactivate(String)}.</p>
     *
     * @return the inactive subscription
     */
    public WebhookSubscription inactivate() {
        return inactivate(null);
    }

    /**
     * Inactivate an account subscription ({@code PUT /accounts/{id}/webhooks/inactivate}).
     *
     * <p><strong>HTTP:</strong> <code>PUT /v1/accounts/{accountId}/webhooks/inactivate</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "events": [
     *       "events_example"
     *     ],
     *     "is_active": true,
     *     "url": null,
     *     "email": null,
     *     "updated_at": null
     *   }
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses:</p><ul>
     * <li>200: The inactivated subscription.</li>
     * <li>401: Missing or invalid credentials.</li>
     * <li>404: Workspace not found.</li>
     * <li>500: Unexpected server error.</li>
     * </ul>
     * <p>Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the machine-readable code when
     * the API sends one. 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param accountId explicit account ID, or {@code null} for the default
     * @return the inactive subscription
     */
    public WebhookSubscription inactivate(String accountId) {
        String id = pathSegment(accountId(accountId), "Account ID");
        logInfo("Inactivating webhook subscription", Map.of());
        return call("Failed to inactivate webhook subscription", () -> http.put("/accounts/" + id + "/webhooks/inactivate", null), WebhookSubscription.class);
    }

    /**
     * List webhook event types ({@code GET /webhooks/event-types}).
     * Select {@code document_approved}, {@code approval_rejected}, {@code signer_handoff}
     * and {@code signer_replaced} explicitly to receive workflow events.
     *
     * <p><strong>HTTP:</strong> <code>GET /v1/webhooks/event-types</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": [
     *     {
     *       "id": "document_ready",
     *       "description": "Triggered when the last Signer of the assignment signs the Document."
     *     }
     *   ]
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses:</p><ul>
     * <li>200: Event types.</li>
     * <li>401: Missing or invalid credentials.</li>
     * <li>500: Unexpected server error.</li>
     * </ul>
     * <p>Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the machine-readable code when
     * the API sends one. 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @return supported event types
     */
    public List<WebhookEventTypeInfo> listEventTypes() {
        return callList("Failed to list webhook event types", () -> http.get("/webhooks/event-types"), WebhookEventTypeInfo.class).getData();
    }

    /**
     * List webhook delivery history ({@code GET /accounts/{id}/webhooks}). Besides paging, the
     * endpoint supports the {@code endpoint_id}, {@code event}, {@code delivered}, {@code from} and
     * {@code to} filters;
     * pass them via {@link ListParams.Builder#extra(String, Object)} using those exact keys, e.g.
     * {@code ListParams.builder().extra("delivered", false).extra("event", "document_ready").build()}.
     *
     * <p>Wire contract, payloads and failures: {@link #listDispatches(ListParams, String)}.</p>
     *
     * @return paginated delivery history for the default account
     */
    public PaginatedResult<WebhookDispatch> listDispatches() {
        return listDispatches(new ListParams(), null);
    }

    /**
     * List delivery history for the default account.
     *
     * <p>Wire contract, payloads and failures: {@link #listDispatches(ListParams, String)}.</p>
     *
     * @param params paging and webhook filters; {@code null} sends no query parameters
     * @return paginated delivery history
     */
    public PaginatedResult<WebhookDispatch> listDispatches(ListParams params) {
        return listDispatches(params, null);
    }

    /**
     * List delivery history for an explicit or default account.
     *
     * <p><strong>HTTP:</strong> <code>GET /v1/accounts/{accountId}/webhooks</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>endpoint_id</code> (query, optional): Only deliveries to this endpoint.</li>
     * <li><code>event</code> (query, optional): Filter by event type (e.g. <code>document_ready</code>).</li>
     * <li><code>delivered</code> (query, optional): Filter by delivery status: <code>true</code> or <code>false</code>.</li>
     * <li><code>from</code> (query, optional): Unix timestamp — only entries after this time.</li>
     * <li><code>to</code> (query, optional): Unix timestamp — only entries before this time.</li>
     * <li><code>page</code> (query, optional): Page number.</li>
     * <li><code>per-page</code> (query, optional): Items per page (20 by default, at most 50).</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": [
     *     {
     *       "resource": "activity_dispatching_history",
     *       "id": "a1b2c3d4e5f6g7h8i9j0k1l2m3n4o5p6",
     *       "event": "document_ready",
     *       "activity_id": 456,
     *       "endpoint": null,
     *       "payload": null,
     *       "delivered": true,
     *       "http_status": null,
     *       "response_body": null,
     *       "error": null,
     *       "created_at": "2024-01-15T10:30:00Z",
     *       "updated_at": "2024-01-15T10:30:00Z"
     *     }
     *   ]
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses:</p><ul>
     * <li>200: Delivery history.</li>
     * <li>400: Filters must be scalar values.</li>
     * <li>401: Missing or invalid credentials.</li>
     * <li>403: The caller lacks the required role or access to every team.</li>
     * <li>404: Workspace not found.</li>
     * <li>500: Unexpected server error.</li>
     * </ul>
     * <p>Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the machine-readable code when
     * the API sends one. 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param params paging and webhook filters; {@code null} sends no query parameters
     * @param accountId explicit account ID, or {@code null} for the default
     * @return paginated delivery history
     */
    public PaginatedResult<WebhookDispatch> listDispatches(ListParams params, String accountId) {
        String id = pathSegment(accountId(accountId), "Account ID");
        Map<String, Object> queryParams = params != null ? params.toQueryParams() : Map.of();
        return callList("Failed to list webhook dispatches", () -> http.get("/accounts/" + id + "/webhooks", queryParams), WebhookDispatch.class);
    }

    /**
     * Retry one delivery in the default account.
     *
     * <p>Wire contract, payloads and failures: {@link #retryDispatch(String, String)}.</p>
     *
     * @param dispatchId delivery-history ID
     * @return the new dispatch entry
     */
    public WebhookDispatch retryDispatch(String dispatchId) {
        return retryDispatch(dispatchId, null);
    }

    /**
     * Retry one delivery ({@code POST /accounts/{id}/webhooks/{dispatchId}/retry}).
     *
     * <p><strong>HTTP:</strong> <code>POST /v1/accounts/{accountId}/webhooks/{historyId}/retry</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>historyId</code> (path, required): The webhook dispatch entry ID to retry.</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "resource": "activity_dispatching_history",
     *     "id": "a1b2c3d4e5f6g7h8i9j0k1l2m3n4o5p6",
     *     "event": "document_ready",
     *     "activity_id": 456,
     *     "endpoint": null,
     *     "payload": null,
     *     "delivered": true,
     *     "http_status": null,
     *     "response_body": null,
     *     "error": null,
     *     "created_at": "2024-01-15T10:30:00Z",
     *     "updated_at": "2024-01-15T10:30:00Z"
     *   }
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses:</p><ul>
     * <li>200: The new dispatch entry.</li>
     * <li>400: The webhook subscription is inactive or the event type is not subscribed; a failed
     * <code>webhook_test</code> entry is never retried: send another test.</li>
     * <li>401: Missing or invalid credentials.</li>
     * <li>404: The webhook entry was not found or does not belong to this account.</li>
     * <li>500: Unexpected server error.</li>
     * </ul>
     * <p>Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the machine-readable code when
     * the API sends one. 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param dispatchId delivery-history ID
     * @param accountId explicit account ID, or {@code null} for the default
     * @return the new dispatch entry
     */
    public WebhookDispatch retryDispatch(String dispatchId, String accountId) {
        String id = pathSegment(accountId(accountId), "Account ID");
        String did = pathSegment(dispatchId, "Dispatch ID");
        return call("Failed to retry webhook dispatch", () -> http.post("/accounts/" + id + "/webhooks/" + did + "/retry", null), WebhookDispatch.class);
    }

    /**
     * List the default account's webhook endpoints, oldest first.
     *
     * <p>Wire contract, payloads and failures: {@link #listEndpoints(String)}.</p>
     *
     * @return the endpoints
     */
    public List<WebhookEndpoint> listEndpoints() {
        return listEndpoints(null);
    }

    /**
     * List an account's webhook endpoints, oldest first.
     *
     * <p><strong>HTTP:</strong> <code>GET /v1/accounts/{accountId}/webhooks/endpoints</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>; OAuth scope
     * <code>account:read</code>.</p>
     * <p>Request body: none.</p>
     * <p>Success 200:</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": [
     *     {
     *       "id": "65f1c2a9b3e4d5f60718293a4b5c6d7e",
     *       "name": "ERP",
     *       "url": "https://example.com/webhooks/assinafy",
     *       "email": "ops@example.invalid",
     *       "events": ["document_ready", "signer_signed_document"],
     *       "is_active": true,
     *       "signing_enabled": true,
     *       "created_at": "2026-10-01T12:00:00Z",
     *       "updated_at": "2026-10-01T12:00:00Z"
     *     }
     *   ]
     * }</pre>
     * <p>Documented HTTP statuses:</p><ul>
     * <li>200: The endpoints.</li>
     * <li>401: Missing or invalid credentials.</li>
     * <li>404: Workspace not found.</li>
     * <li>500: Unexpected server error.</li>
     * </ul>
     * <p>Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the machine-readable code when
     * the API sends one. 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param accountId explicit account ID, or {@code null} for the default
     * @return the endpoints
     */
    public List<WebhookEndpoint> listEndpoints(String accountId) {
        String id = pathSegment(accountId(accountId), "Account ID");
        return callList("Failed to list webhook endpoints", () -> http.get(endpointsPath(id)), WebhookEndpoint.class).getData();
    }

    /**
     * List endpoints whose registered URL exactly matches {@code url} in the default account.
     *
     * <p>Wire contract, payloads and failures: {@link #listEndpointsByUrl(String, String)}.</p>
     *
     * @param url exact registered endpoint URL
     * @return matching endpoints
     */
    public List<WebhookEndpoint> listEndpointsByUrl(String url) {
        return listEndpointsByUrl(url, null);
    }

    /**
     * List endpoints by exact registered URL.
     *
     * <p><strong>HTTP:</strong> <code>GET /v1/accounts/{accountId}/webhooks/endpoints?url=...</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>; OAuth scope
     * <code>account:read</code>.</p>
     * <p>The query URL is sent as one encoded value. Existing HTTP endpoint URLs remain valid as a
     * lookup key, although newly created or changed endpoint URLs must use HTTPS.</p>
     * <p>Success 200: the same endpoint array returned by {@link #listEndpoints(String)}. Non-2xx
     * HTTP or envelope statuses raise the standard SDK exception hierarchy.</p>
     *
     * @param url exact registered endpoint URL
     * @param accountId explicit account ID, or {@code null} for the default
     * @return matching endpoints
     * @throws ValidationException if the URL or account ID is missing or invalid
     */
    public List<WebhookEndpoint> listEndpointsByUrl(String url, String accountId) {
        requireWebhookUrl(url, true);
        String id = pathSegment(accountId(accountId), "Account ID");
        return callList("Failed to list webhook endpoints",
                () -> http.get(endpointsPath(id), Map.of("url", url)), WebhookEndpoint.class).getData();
    }

    /**
     * Create a webhook endpoint in the default account.
     *
     * <p>Wire contract, payloads and failures: {@link #createEndpoint(WebhookEndpointRequest, String)}.</p>
     *
     * @param request URL, email, events, and optional name, active and signing flags
     * @return the created endpoint
     */
    public WebhookEndpoint createEndpoint(WebhookEndpointRequest request) {
        return createEndpoint(request, null);
    }

    /**
     * Create a webhook endpoint. {@code url} and {@code email} are required; when {@code events}
     * is null the SDK subscribes to the same default set as {@link #register}. The API defaults
     * {@code is_active} to {@code true} and {@code signing_enabled} to {@code false}. When signing is
     * enabled, store {@link WebhookEndpoint#getSecret()} from this response immediately. OAuth
     * applications cannot read it later, but may rotate it with {@link #rotateEndpointSecret}.
     *
     * <p><strong>HTTP:</strong> <code>POST /v1/accounts/{accountId}/webhooks/endpoints</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>; OAuth scope
     * <code>webhooks:write</code>.</p>
     * <p>Request body:</p>
     * <pre>{
     *   "url": "https://example.com/webhooks/assinafy",
     *   "email": "ops@example.invalid",
     *   "events": ["document_ready", "signer_signed_document"],
     *   "name": "ERP",
     *   "is_active": true,
     *   "signing_enabled": true
     * }</pre>
     * <p>Success 200: the complete endpoint shape from {@link #listEndpoints(String)}, plus
     * {@code "secret":"whsec_..."} in {@code data} when signing is enabled.</p>
     * <p>Documented HTTP statuses:</p><ul>
     * <li>200: The created endpoint.</li>
     * <li>400: One or more fields failed validation.</li>
     * <li>401: Missing or invalid credentials.</li>
     * <li>403: The account already has as many endpoints as its plan allows.</li>
     * <li>404: Workspace not found.</li>
     * <li>500: Unexpected server error.</li>
     * </ul>
     * <p>Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the machine-readable code when
     * the API sends one. 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param request URL, email, events, and optional name, active and signing flags
     * @param accountId explicit account ID, or {@code null} for the default
     * @return the created endpoint
     * @throws ValidationException if the URL is not an absolute HTTPS URL or the email is invalid
     */
    public WebhookEndpoint createEndpoint(WebhookEndpointRequest request, String accountId) {
        if (request == null) throw new ValidationException("Webhook endpoint request is required");
        requireWebhookUrl(request.getUrl());
        requireEmail(request.getEmail());
        String id = pathSegment(accountId(accountId), "Account ID");
        Map<String, Object> body = toMap(request);
        if (request.getEvents() == null) body.put("events", DEFAULT_EVENTS);
        logInfo("Creating webhook endpoint", Map.of());
        String json = serialise(body);
        return call("Failed to create webhook endpoint", () -> http.post(endpointsPath(id), json), WebhookEndpoint.class);
    }

    /**
     * Fetch one webhook endpoint of the default account.
     *
     * <p>Wire contract, payloads and failures: {@link #getEndpoint(String, String)}.</p>
     *
     * @param endpointId endpoint ID
     * @return the endpoint
     */
    public WebhookEndpoint getEndpoint(String endpointId) {
        return getEndpoint(endpointId, null);
    }

    /**
     * Fetch one webhook endpoint.
     *
     * <p><strong>HTTP:</strong> <code>GET /v1/accounts/{accountId}/webhooks/endpoints/{endpointId}</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>; OAuth scope
     * <code>account:read</code>.</p>
     * <p>Request body: none. Success 200: one endpoint, shaped as in {@link #listEndpoints(String)}.</p>
     * <p>Documented HTTP statuses:</p><ul>
     * <li>200: The endpoint.</li>
     * <li>401: Missing or invalid credentials.</li>
     * <li>404: The requested resource does not exist.</li>
     * <li>500: Unexpected server error.</li>
     * </ul>
     * <p>Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the machine-readable code when
     * the API sends one. 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param endpointId endpoint ID
     * @param accountId explicit account ID, or {@code null} for the default
     * @return the endpoint
     */
    public WebhookEndpoint getEndpoint(String endpointId, String accountId) {
        String path = endpointPath(endpointId, accountId);
        return call("Failed to fetch webhook endpoint", () -> http.get(path), WebhookEndpoint.class);
    }

    /**
     * Update a webhook endpoint of the default account.
     *
     * <p>Wire contract, payloads and failures: {@link #updateEndpoint(String, WebhookEndpointRequest, String)}.</p>
     *
     * @param endpointId endpoint ID
     * @param request the fields to change
     * @return the updated endpoint
     */
    public WebhookEndpoint updateEndpoint(String endpointId, WebhookEndpointRequest request) {
        return updateEndpoint(endpointId, request, null);
    }

    /**
     * Update a webhook endpoint. Only the fields set on {@code request} are sent and changed.
     * Setting {@code signing_enabled} to {@code true} generates a secret when the endpoint has none
     * and keeps the current one otherwise; setting it to {@code false} discards the secret. A
     * request that turns signing on returns the new secret once in {@link WebhookEndpoint#getSecret()}.
     *
     * <p><strong>HTTP:</strong> <code>PUT /v1/accounts/{accountId}/webhooks/endpoints/{endpointId}</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>; OAuth scope
     * <code>webhooks:write</code>.</p>
     * <p>Request body (any subset):</p>
     * <pre>{
     *   "url": "https://example.com/webhooks/assinafy",
     *   "email": "ops@example.invalid",
     *   "events": ["document_ready"],
     *   "name": "ERP",
     *   "is_active": false,
     *   "signing_enabled": true
     * }</pre>
     * <p>Success 200: the updated endpoint, shaped as in {@link #listEndpoints(String)}, plus the
     * one-time {@code secret} when this request turns signing on.</p>
     * <p>Documented HTTP statuses:</p><ul>
     * <li>200: The updated endpoint.</li>
     * <li>400: One or more fields failed validation.</li>
     * <li>401: Missing or invalid credentials.</li>
     * <li>404: The requested resource does not exist.</li>
     * <li>500: Unexpected server error.</li>
     * </ul>
     * <p>Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the machine-readable code when
     * the API sends one. 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param endpointId endpoint ID
     * @param request the fields to change
     * @param accountId explicit account ID, or {@code null} for the default
     * @return the updated endpoint
     * @throws ValidationException if no field is set, or a set URL or email is invalid
     */
    public WebhookEndpoint updateEndpoint(String endpointId, WebhookEndpointRequest request, String accountId) {
        Map<String, Object> body = toMap(request);
        if (body.isEmpty()) throw new ValidationException("At least one webhook endpoint field is required");
        if (request.getUrl() != null) requireWebhookUrl(request.getUrl());
        if (request.getEmail() != null) requireEmail(request.getEmail());
        String path = endpointPath(endpointId, accountId);
        String json = serialise(body);
        return call("Failed to update webhook endpoint", () -> http.put(path, json), WebhookEndpoint.class);
    }

    /**
     * Delete a webhook endpoint of the default account.
     *
     * <p>Wire contract, payloads and failures: {@link #deleteEndpoint(String, String)}.</p>
     *
     * @param endpointId endpoint ID
     */
    public void deleteEndpoint(String endpointId) {
        deleteEndpoint(endpointId, null);
    }

    /**
     * Stop delivering events to an endpoint and free its slot.
     *
     * <p><strong>HTTP:</strong> <code>DELETE /v1/accounts/{accountId}/webhooks/endpoints/{endpointId}</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>; OAuth scope
     * <code>webhooks:write</code>.</p>
     * <p>Request body: none. Success 200: <code>{"status": 200, "message": "", "data": []}</code>.</p>
     * <p>Documented HTTP statuses:</p><ul>
     * <li>200: Endpoint deleted.</li>
     * <li>401: Missing or invalid credentials.</li>
     * <li>404: The requested resource does not exist.</li>
     * <li>500: Unexpected server error.</li>
     * </ul>
     * <p>Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the machine-readable code when
     * the API sends one. 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param endpointId endpoint ID
     * @param accountId explicit account ID, or {@code null} for the default
     */
    public void deleteEndpoint(String endpointId, String accountId) {
        String path = endpointPath(endpointId, accountId);
        logInfo("Deleting webhook endpoint", Map.of());
        callVoid("Failed to delete webhook endpoint", () -> http.delete(path));
    }

    /**
     * Fetch the signing secret of an endpoint in the default account.
     *
     * <p>Wire contract, payloads and failures: {@link #getEndpointSecret(String, String)}.</p>
     *
     * @param endpointId endpoint ID
     * @return the {@code whsec_} secret
     */
    public String getEndpointSecret(String endpointId) {
        return getEndpointSecret(endpointId, null);
    }

    /**
     * Fetch the secret that signs deliveries to an endpoint. Pass it to
     * {@link com.assinafy.sdk.util.WebhookSignature#verify(String, Map, byte[])}. Not available to
     * OAuth applications.
     *
     * <p><strong>HTTP:</strong> <code>GET /v1/accounts/{accountId}/webhooks/endpoints/{endpointId}/secret</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Request body: none. Success 200:</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": { "secret": "whsec_MfKQ9r8GKYqrTwjUPD8ILPZIo2LaLaSw" }
     * }</pre>
     * <p>Documented HTTP statuses:</p><ul>
     * <li>200: The secret.</li>
     * <li>400: Signing is not enabled for this endpoint.</li>
     * <li>401: Missing or invalid credentials.</li>
     * <li>404: The requested resource does not exist.</li>
     * <li>500: Unexpected server error.</li>
     * </ul>
     * <p>Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the machine-readable code when
     * the API sends one. 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param endpointId endpoint ID
     * @param accountId explicit account ID, or {@code null} for the default
     * @return the {@code whsec_} secret
     */
    public String getEndpointSecret(String endpointId, String accountId) {
        String path = endpointPath(endpointId, accountId) + "/secret";
        return secret(callMap("Failed to fetch webhook endpoint secret", () -> http.get(path)));
    }

    /**
     * Rotate the signing secret of an endpoint in the default account.
     *
     * <p>Wire contract, payloads and failures: {@link #rotateEndpointSecret(String, String)}.</p>
     *
     * @param endpointId endpoint ID
     * @return the new {@code whsec_} secret
     */
    public String rotateEndpointSecret(String endpointId) {
        return rotateEndpointSecret(endpointId, null);
    }

    /**
     * Replace an endpoint's signing secret. The old secret stops working immediately, so update
     * the receiver right away. OAuth applications require the <code>webhooks:write</code> scope.
     *
     * <p><strong>HTTP:</strong> <code>POST /v1/accounts/{accountId}/webhooks/endpoints/{endpointId}/secret/rotate</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>; OAuth scope
     * <code>webhooks:write</code>.</p>
     * <p>Request body: <code>{"keep_previous": false}</code>. Success 200: the new secret, shaped as
     * in {@link #getEndpointSecret(String, String)}.</p>
     * <p>Documented HTTP statuses:</p><ul>
     * <li>200: The new secret.</li>
     * <li>400: Signing is not enabled for this endpoint, or <code>keep_previous</code> is not a
     * boolean.</li>
     * <li>401: Missing or invalid credentials.</li>
     * <li>404: The requested resource does not exist.</li>
     * <li>500: Unexpected server error.</li>
     * </ul>
     * <p>Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the machine-readable code when
     * the API sends one. 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param endpointId endpoint ID
     * @param accountId explicit account ID, or {@code null} for the default
     * @return the new {@code whsec_} secret
     */
    public String rotateEndpointSecret(String endpointId, String accountId) {
        return rotateEndpointSecret(endpointId, false, accountId).getSecret();
    }

    /**
     * Delete the endpoint with an exactly matching registered URL in the default account.
     * <p>Wire contract and failures: {@link #deleteEndpointByUrl(String, String)}.</p>
     * @param url exact registered endpoint URL
     * @throws ValidationException if the URL or default account is missing or invalid
     */
    public void deleteEndpointByUrl(String url) {
        deleteEndpointByUrl(url, null);
    }

    /**
     * Delete a webhook endpoint by its exact registered URL and free its slot.
     * <p><strong>HTTP:</strong> {@code DELETE /v1/accounts/{accountId}/webhooks/endpoints?url=...}.
     * Uses the configured API key or bearer token ({@code webhooks:write} for OAuth).
     * URL is percent-encoded as a query value; no body. Only an exact registered URL matches.</p>
     * <pre>{"status":200,"message":"","data":[]}</pre>
     * <p>The success payload is discarded.</p>
     * <p>Documented HTTP statuses:</p><ul>
     * <li>200: Endpoint deleted.</li>
     * <li>400: <code>url</code> is missing.</li>
     * <li>401: Missing or invalid credentials.</li>
     * <li>404: The requested resource does not exist.</li>
     * <li>500: Unexpected server error.</li>
     * </ul>
     * <p>Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the machine-readable code when
     * the API sends one. 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     * @param url exact registered endpoint URL
     * @param accountId explicit account ID, or null for the default
     * @throws ValidationException if the URL or account ID is missing or invalid
     */
    public void deleteEndpointByUrl(String url, String accountId) {
        requireWebhookUrl(url, true);
        String id = pathSegment(accountId(accountId), "Account ID");
        String path = endpointsPath(id) + "?url=" + encode(url);
        callVoid("Failed to delete webhook endpoint by URL", () -> http.delete(path));
    }

    private static String endpointsPath(String accountSegment) {
        return "/accounts/" + accountSegment + "/webhooks/endpoints";
    }

    private String endpointPath(String endpointId, String accountId) {
        String id = pathSegment(accountId(accountId), "Account ID");
        return endpointsPath(id) + "/" + pathSegment(endpointId, "Endpoint ID");
    }

    private static String secret(Map<String, Object> data) {
        return data.get("secret") instanceof String secret ? secret : null;
    }

    private static void requireWebhookUrl(String value) {
        requireWebhookUrl(value, false);
    }

    private static void requireWebhookUrl(String value, boolean allowStoredHttp) {
        if (value == null || value.isBlank()) throw new ValidationException("Webhook URL is required");
        try {
            URI url = URI.create(value);
            String scheme = url.getScheme();
            if (("https".equalsIgnoreCase(scheme)
                    || allowStoredHttp && "http".equalsIgnoreCase(scheme)) && url.getHost() != null) return;
        } catch (IllegalArgumentException ignored) {
            // falls through to the validation error
        }
        throw new ValidationException("Webhook URL must be an absolute HTTPS URL");
    }

    /**
     * Send a test delivery.
     * <p><strong>HTTP:</strong> {@code POST /v1/accounts/{accountId}/webhooks/endpoints/{endpointId}/test}.
 * Sends the endpoint one <code>webhook_test</code> event now, signed and sent like any delivery, and returns the entry of that attempt (<code>kind: manual</code>, also listed in the delivery history). It goes to this endpoint only, whatever events it subscribes to, and also while the endpoint is paused or inactive; it neither lifts a pause nor counts toward one. The endpoint has 10 seconds to answer. Its <code>payload</code> and <code>origin</code> are <code>null</code>; the endpoint object carries its id, name, url, events and status, never its secret. No endpoint can subscribe to <code>webhook_test</code>, and it is not listed in <code>GET /webhooks/event-types</code>. The event names the endpoint as its <code>subject</code> and <code>object</code> and carries nothing about the workspace beyond <code>account_id</code>: no billing and no members. Up to 10 tests per user every 10 minutes. Requires the <code>webhooks:write</code> OAuth scope.</p>
     * <p>Authentication: configured API key or bearer token.</p>
     * <p>Request: none.</p>
     * <p>Success (application/json):</p><pre>{"status": 200, "message": "", "data": {"resource": "value", "id": "value", "event": "value", "activity_id": 1, "endpoint_id": "value", "endpoint": "value", "payload": {}, "delivered": true, "webhook_id": "value", "attempt": 1, "kind": "scheduled", "will_retry": true, "duration_ms": 1, "http_status": 1, "response_body": "value", "error": "value", "created_at": "2026-12-31T12:00:00Z", "updated_at": "2026-12-31T12:00:00Z"}}</pre>
     * <p>Documented HTTP statuses:</p><ul>
     * <li>200: The entry of the test delivery.</li>
     * <li>401: Missing or invalid credentials.</li>
     * <li>404: The requested resource does not exist.</li>
     * <li>429: Rate limit exceeded.</li>
     * <li>500: Unexpected server error.</li>
     * </ul>
     * <p>Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the machine-readable code when
     * the API sends one. 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     * @param endpointId endpoint that receives one test delivery
     * @param accountId explicit workspace ID, or null for the default
     * @return the delivery-history entry of the test attempt
     * @throws ValidationException if the endpoint or account ID is blank
     */
    public WebhookDispatch testEndpoint(String endpointId, String accountId) {
        String path = endpointPath(endpointId, accountId) + "/test";
        return call("Failed to test webhook endpoint", () -> http.post(path, null), WebhookDispatch.class);
    }

    /**
     * Send a test delivery to an endpoint of the default account.
     *
     * <p>Wire contract, payloads and failures: {@link #testEndpoint(String, String)}.</p>
     *
     * @param endpointId endpoint that receives one test delivery
     * @return the delivery-history entry of the test attempt
     */
    public WebhookDispatch testEndpoint(String endpointId) { return testEndpoint(endpointId, null); }

    /**
     * Rotate webhook endpoint signing secret.
     * <p><strong>HTTP:</strong> {@code POST /v1/accounts/{accountId}/webhooks/endpoints/{endpointId}/secret/rotate}.
     * Replace the endpoint's signing secret and return the new one. The old secret stops working immediately, so update your receiver right away; or send <code>keep_previous: true</code> to keep it signing deliveries beside the new one for 24 hours (<code>previous_secret_expires_at</code>): during that time <code>webhook-signature</code> carries both signatures, so your receiver can switch to the new secret without failing verification. Only the secret just replaced is kept: rotating again within those 24 hours stops the one kept before. Two rotations sent at once take effect one after the other, each answering the secret it set. Returns <code>400</code> when signing is disabled or <code>keep_previous</code> is not a boolean. Requires the <code>webhooks:write</code> OAuth scope.</p>
     * <p>Authentication: configured API key or bearer token.</p>
     * <p>Request: {"keep_previous": true}.</p>
     * <p>Success (application/json):</p><pre>{"status": 200, "message": "", "data": {"secret": "value", "previous_secret_expires_at": "2026-12-31T12:00:00Z"}}</pre>
     * <p>Documented HTTP statuses:</p><ul>
     * <li>200: The new secret.</li>
     * <li>400: Signing is not enabled for this endpoint, or <code>keep_previous</code> is not a
     * boolean.</li>
     * <li>401: Missing or invalid credentials.</li>
     * <li>404: The requested resource does not exist.</li>
     * <li>500: Unexpected server error.</li>
     * </ul>
     * <p>Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the machine-readable code when
     * the API sends one. 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     * @param endpointId webhook endpoint ID
     * @param keepPrevious keep the just-replaced secret signing for 24 hours
     * @param accountId explicit workspace ID, or null for the default
     * @return the new secret and, when the previous one is kept, the time it stops signing
     * @throws ValidationException if the endpoint or account ID is blank
     */
    public WebhookEndpointSecret rotateEndpointSecret(String endpointId, boolean keepPrevious, String accountId) {
        String path = endpointPath(endpointId, accountId) + "/secret/rotate";
        String json = serialise(Map.of("keep_previous", keepPrevious));
        logInfo("Rotating webhook endpoint secret", Map.of());
        return call("Failed to rotate webhook endpoint secret", () -> http.post(path, json), WebhookEndpointSecret.class);
    }

    /**
     * Rotate the signing secret of an endpoint in the default account.
     *
     * <p>Wire contract, payloads and failures: {@link #rotateEndpointSecret(String, boolean, String)}.</p>
     *
     * @param endpointId endpoint ID
     * @param keepPrevious keep the previous secret signing for 24 hours
     * @return the new secret and, when the previous one is kept, the time it stops signing
     */
    public WebhookEndpointSecret rotateEndpointSecret(String endpointId, boolean keepPrevious) { return rotateEndpointSecret(endpointId, keepPrevious, null); }

}
