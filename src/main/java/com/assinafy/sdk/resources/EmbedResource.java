package com.assinafy.sdk.resources;

import com.assinafy.sdk.Logger;
import com.assinafy.sdk.exceptions.ValidationException;
import com.assinafy.sdk.http.ApiHttpClient;
import com.assinafy.sdk.models.EmbedOrigin;
import com.assinafy.sdk.models.EmbedSession;
import com.assinafy.sdk.models.EmbedSessionExchange;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Map;

/** Operations for embed. */
public class EmbedResource extends BaseResource {
    /** Creates a resource.
     * @param http transport
     * @param defaultAccountId default workspace ID
     * @param logger optional logger
     */
    public EmbedResource(ApiHttpClient http, String defaultAccountId, Logger logger) {
        super(http, defaultAccountId, logger);
    }

    /** Creates a resource with no logger.
     * @param http transport
     * @param defaultAccountId default workspace ID
     */
    public EmbedResource(ApiHttpClient http, String defaultAccountId) { super(http, defaultAccountId); }

    /**
     * List embed origins.
     *
     * <p>List the origins allowed to embed the workspace's signing pages, oldest first. Returns
     * <code>403</code> with code <code>PlanRestricted</code> when the workspace's plan does not
     * include embedded signing. Not available to OAuth applications.</p>
     *
     * <p><strong>HTTP:</strong> <code>GET /v1/accounts/{accountId}/embed-origins</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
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
     *       "id": "6f1c2a9e0b",
     *       "origin": "https://app.example.invalid",
     *       "created_at": "2026-11-04T12:05:00Z"
     *     }
     *   ]
     * }</pre>
     * <p>Documented HTTP statuses: 200 The allowed origins; 401 Missing or invalid credentials; 403
     * Authenticated but not allowed to perform this action; 404 Workspace not found; 500 Unexpected server error. Non-2xx
     * HTTP or numeric envelope statuses raise <code>ApiException</code>; 401/403 raise
     * <code>AuthenticationException</code>, 429 raises <code>RateLimitException</code>, and I/O
     * failures raise <code>NetworkException</code>. Invalid local arguments raise
     * <code>ValidationException</code> before a request.</p>
     *
     * @param accountId explicit workspace ID, or null for default
     * @return the allowed origins, oldest first
     * @throws ValidationException if local arguments are invalid
     */
    public List<EmbedOrigin> listOrigins(String accountId) {
        String path = originsPath(accountId);
        return callList("Failed to list embed origins", () -> http.get(path), EmbedOrigin.class).getData();
    }

    /** Uses the default account. See {@link listOrigins(String)}.
     * @return the unwrapped result
     */
    public List<EmbedOrigin> listOrigins() { return listOrigins(null); }

    /**
     * Add embed origin.
     *
     * <p>Allow one more origin to embed the workspace's signing pages. An origin is an exact
     * <code>scheme://host[:port]</code>: <code>https</code> (or <code>http</code> for
     * <code>localhost</code> and <code>127.0.0.1</code> only), with no path, query, fragment,
     * credentials or wildcard. The host is lowercased and a trailing <code>/</code> and the default
     * port are dropped. Returns <code>400</code> when the origin is invalid, already registered, or
     * the workspace already has 10 origins. Returns <code>403</code> with code
     * <code>PlanRestricted</code> when the workspace's plan does not include embedded signing. Not
     * available to OAuth applications.</p>
     *
     * <p><strong>HTTP:</strong> <code>POST /v1/accounts/{accountId}/embed-origins</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * </ul>
     * <p>Request body: <code>application/json</code>. Illustrative payload with the documented
     * fields; optional fields may be absent or null.</p>
     * <pre>{
     *   "origin": "https://app.example.invalid"
     * }</pre>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented
     * fields; optional fields may be absent or null. The SDK returns the <code>data</code>
     * value.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "id": "6f1c2a9e0b",
     *     "origin": "https://app.example.invalid",
     *     "created_at": "2026-11-04T12:05:00Z"
     *   }
     * }</pre>
     * <p>Documented HTTP statuses: 200 The origin added; 400 One or more fields failed validation;
     * 401 Missing or invalid credentials; 403 Authenticated but not allowed to perform this action;
     * 404 Workspace not found; 500 Unexpected server error. Non-2xx HTTP or numeric envelope statuses raise
     * <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param origin exact HTTPS origin; HTTP only for localhost or 127.0.0.1
     * @param accountId explicit workspace ID, or null for default
     * @return the origin added
     * @throws ValidationException if local arguments are invalid
     */
    public EmbedOrigin addOrigin(String origin, String accountId) {
        String path = originsPath(accountId);
        validateOrigin(origin);
        String json = serialise(Map.of("origin", origin));
        return call("Failed to add embed origin", () -> http.post(path, json), EmbedOrigin.class);
    }

    /** Uses the default account. See {@link addOrigin(String, String)}.
     * @param origin exact HTTPS origin; HTTP only for localhost or 127.0.0.1
     * @return the unwrapped result
     */
    public EmbedOrigin addOrigin(String origin) { return addOrigin(origin, null); }

    /**
     * Update embed origin.
     *
     * <p>Replace one allowed origin with another, keeping its <code>id</code>. The same rules as
     * <strong>Add embed origin</strong> apply. Returns <code>400</code> when the new origin is
     * invalid or another entry already has it. Returns <code>403</code> with code
     * <code>PlanRestricted</code> when the workspace's plan does not include embedded signing. Not
     * available to OAuth applications.</p>
     *
     * <p><strong>HTTP:</strong> <code>PUT /v1/accounts/{accountId}/embed-origins/{originId}</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>originId</code> (path, required): The embed origin ID.</li>
     * </ul>
     * <p>Request body: <code>application/json</code>. Illustrative payload with the documented
     * fields; optional fields may be absent or null.</p>
     * <pre>{
     *   "origin": "https://app.example.invalid"
     * }</pre>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented
     * fields; optional fields may be absent or null. The SDK returns the <code>data</code>
     * value.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "id": "6f1c2a9e0b",
     *     "origin": "https://app.example.invalid",
     *     "created_at": "2026-11-04T12:05:00Z"
     *   }
     * }</pre>
     * <p>Documented HTTP statuses: 200 The updated origin; 400 One or more fields failed
     * validation; 401 Missing or invalid credentials; 403 Authenticated but not allowed to perform
     * this action; 404 The requested resource does not exist; 500 Unexpected server error. Non-2xx
     * HTTP or numeric envelope statuses raise <code>ApiException</code>; 401/403 raise
     * <code>AuthenticationException</code>, 429 raises <code>RateLimitException</code>, and I/O
     * failures raise <code>NetworkException</code>. Invalid local arguments raise
     * <code>ValidationException</code> before a request.</p>
     *
     * @param originId registered origin ID
     * @param origin replacement exact origin
     * @param accountId explicit workspace ID, or null for default
     * @return the updated origin
     * @throws ValidationException if local arguments are invalid
     */
    public EmbedOrigin updateOrigin(String originId, String origin, String accountId) {
        String path = originsPath(accountId) + "/" + pathSegment(originId, "Origin ID");
        validateOrigin(origin);
        String json = serialise(Map.of("origin", origin));
        return call("Failed to update embed origin", () -> http.put(path, json), EmbedOrigin.class);
    }

    /** Uses the default account. See {@link updateOrigin(String, String, String)}.
     * @param originId registered origin ID
     * @param origin replacement exact origin
     * @return the unwrapped result
     */
    public EmbedOrigin updateOrigin(String originId, String origin) { return updateOrigin(originId, origin, null); }

    /**
     * Remove embed origin.
     *
     * <p>Stop allowing an origin to embed the workspace's signing pages. Removing the last origin
     * disables embedding: new sessions return <code>409</code> with code
     * <code>embed_origins_missing</code>. Returns <code>403</code> with code
     * <code>PlanRestricted</code> when the workspace's plan does not include embedded signing. Not
     * available to OAuth applications.</p>
     *
     * <p><strong>HTTP:</strong> <code>DELETE
     * /v1/accounts/{accountId}/embed-origins/{originId}</code>. <strong>Authentication:</strong>
     * Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>originId</code> (path, required): The embed origin ID.</li>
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
     * <p>Documented HTTP statuses: 200 Origin removed; 401 Missing or invalid credentials; 403
     * Authenticated but not allowed to perform this action; 404 The requested resource does not
     * exist; 500 Unexpected server error. Non-2xx HTTP or numeric envelope statuses raise
     * <code>ApiException</code>; 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param originId registered origin ID
     * @param accountId explicit workspace ID, or null for default
     * @throws ValidationException if local arguments are invalid
     */
    public void deleteOrigin(String originId, String accountId) {
        String path = originsPath(accountId) + "/" + pathSegment(originId, "Origin ID");
        callVoid("Failed to remove embed origin", () -> http.delete(path));
    }

    /** Uses the default account. See {@link deleteOrigin(String, String)}.
     * @param originId registered origin ID
     */
    public void deleteOrigin(String originId) { deleteOrigin(originId, null); }

    /**
     * Create an embed session.
     *
     * <p>Mint a single-use embed URL for a signer created with <code>embedded: true</code>. Load
     * the URL in an iframe on one of the workspace's embed origins within 5 minutes; opening it
     * spends the token, so mint a fresh one each time the signer opens the page. The signer's
     * access code is never returned. Refused with <code>400</code>
     * (<code>embed_not_enabled_for_signer</code>) for a signer that is not embedded,
     * <code>409</code> when the signer already finished (<code>already_signed</code>), the document
     * is still being uploaded or processed (<code>document_not_ready</code>: retry in a moment),
     * the document can no longer be signed or the signer's step has not started
     * (<code>document_unavailable</code>), or the workspace has no embed origin
     * (<code>embed_origins_missing</code>), <code>403</code> with code <code>PlanRestricted</code>
     * when the plan does not include embedded signing, <code>403</code> for a member who is not an
     * owner or organizer, and <code>429</code> after 30 sessions for one signer of an assignment
     * in an hour.</p>
     *
     * <p><strong>HTTP:</strong> <code>POST
     * /v1/documents/{documentId}/assignments/{assignmentId}/signers/{signerId}/embed-sessions</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>documentId</code> (path, required): Document ID.</li>
     * <li><code>assignmentId</code> (path, required): The assignment ID.</li>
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
     *     "url": "https://app.assinafy.com.br/embed/3f2c9a1e5b7d4c68a0e1f2b3c4d5e6f708192a3b4c5d6e7f8091a2b3c4d5e6f7",
     *     "expires_at": "2026-11-04T12:05:00Z"
     *   }
     * }</pre>
     * <p>Documented HTTP statuses: 200 The embed session; 400 The request was rejected because of
     * its current state or invalid input; 401 Missing or invalid credentials; 403 Authenticated but
     * not allowed to perform this action; 404 The document, assignment or signer was not found; 409
     * The signer can not sign right now (<code>already_signed</code>,
     * <code>document_not_ready</code>, <code>document_unavailable</code>), or the workspace has no
     * embed origin (<code>embed_origins_missing</code>); 429 More than 30 sessions for this signer
     * of the assignment in an hour, or too many API requests (see
     * {@link com.assinafy.sdk.exceptions.RateLimitException}); 500 Unexpected server error. {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the refusal code when the API
     * sends one. Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; 401/403
     * raise <code>AuthenticationException</code>, 429 raises <code>RateLimitException</code>, and
     * I/O failures raise <code>NetworkException</code>. Invalid local arguments raise
     * <code>ValidationException</code> before a request.</p>
     *
     * @param documentId document ID
     * @param assignmentId assignment ID
     * @param signerId embedded signer ID
     * @return the single-use embed URL and its expiry
     * @throws ValidationException if local arguments are invalid
     */
    public EmbedSession createSession(String documentId, String assignmentId, String signerId) {
        String path = "/documents/" + pathSegment(documentId, "Document ID")
                + "/assignments/" + pathSegment(assignmentId, "Assignment ID")
                + "/signers/" + pathSegment(signerId, "Signer ID") + "/embed-sessions";
        return call("Failed to create embed session", () -> http.post(path, null), EmbedSession.class);
    }

    /**
     * Exchange an embed session.
     *
     * <p>Called by Assinafy's embed page, not by integrations. Public: the token is the credential.
     * Trades a session token for the signer's access code, once; the token is spent even when the
     * call is refused with <code>409</code>. An unknown, expired or already used token returns
     * <code>410</code> with code <code>embed_session_invalid</code>. Returns <code>409</code> when
     * the signer or document can no longer sign.</p>
     *
     * <p><strong>HTTP:</strong> <code>POST /v1/embed/sessions/{token}/exchange</code>.
     * <strong>Authentication:</strong> Public (no SDK credential).</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>token</code> (path, required): The 64-character session token from the embed
     * URL.</li>
     * </ul>
     * <p>Request body: <code>application/json</code>. Illustrative payload with the documented
     * fields; optional fields may be absent or null.</p>
     * <pre>{
     *   "parent_origin": "https://app.example.invalid"
     * }</pre>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented
     * fields; optional fields may be absent or null. The SDK returns the <code>data</code>
     * value.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "signer_access_code": "signer_access_code_example",
     *     "signer_id": "6f1c2a9e0b",
     *     "document_id": "5e0b1c2a9f",
     *     "verification_method": "Email",
     *     "embed_origins": [
     *       "https://app.example.invalid"
     *     ]
     *   }
     * }</pre>
     * <p>Documented HTTP statuses: 200 The signing session; 400 Invalid input; 409 The signer or document can not sign
     * right now (<code>already_signed</code>, <code>document_not_ready</code>,
     * <code>document_unavailable</code>); 410 Unknown, expired or already used token
     * (<code>embed_session_invalid</code>); 500 Unexpected server error. {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the refusal code when the API
     * sends one. Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; 401/403
     * raise <code>AuthenticationException</code>, 429 raises <code>RateLimitException</code>, and
     * I/O failures raise <code>NetworkException</code>. Invalid local arguments raise
     * <code>ValidationException</code> before a request.</p>
     *
     * @param token single-use session token; only the embed page should exchange it
     * @param parentOrigin optional origin hosting the iframe, up to 255 characters; the API records it
     *                     without verifying it
     * @return the signer access code and signing context
     * @throws ValidationException if local arguments are invalid
     */
    public EmbedSessionExchange exchangeSession(String token, String parentOrigin) {
        requireId(token, "Embed token");
        if (token.length() != 64) throw new ValidationException("Embed token must have 64 characters");
        String path = "/embed/sessions/" + pathSegment(token, "Embed token") + "/exchange";
        if (parentOrigin != null) {
            validateOrigin(parentOrigin);
            requireText(parentOrigin, "Parent origin", 255);
        }
        String json = serialise(parentOrigin == null ? Map.of() : Map.of("parent_origin", parentOrigin));
        return call("Failed to exchange embed session", () -> http.post(path, json), EmbedSessionExchange.class);
    }

    private String originsPath(String account) {
        return "/accounts/" + pathSegment(accountId(account), "Account ID") + "/embed-origins";
    }

    private static void validateOrigin(String origin) {
        try {
            URI uri = new URI(origin == null ? "" : origin);
            String host = uri.getHost();
            boolean https = "https".equalsIgnoreCase(uri.getScheme());
            boolean localHttp = "http".equalsIgnoreCase(uri.getScheme())
                    && ("localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host));
            if ((!https && !localHttp) || host == null || uri.getRawUserInfo() != null
                    || uri.getRawQuery() != null || uri.getRawFragment() != null
                    || (!uri.getRawPath().isEmpty() && !"/".equals(uri.getRawPath()))
                    || uri.getPort() > 65535 || uri.getPort() == 0) {
                throw new ValidationException("Origin must be an exact HTTPS origin without credentials, path, query or fragment");
            }
        } catch (URISyntaxException error) {
            throw new ValidationException("Invalid embed origin");
        }
    }
}
