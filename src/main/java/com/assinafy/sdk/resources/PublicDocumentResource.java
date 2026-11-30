package com.assinafy.sdk.resources;

import com.assinafy.sdk.Logger;
import com.assinafy.sdk.exceptions.ValidationException;
import com.assinafy.sdk.http.ApiHttpClient;
import com.assinafy.sdk.models.Document;
import com.assinafy.sdk.models.TokenDelivery;
import com.assinafy.sdk.util.ResponseHandler;

import java.util.Map;

/**
 * Public document endpoints — basic info lookup and send-token. These endpoints do not
 * require an authenticated session; the default transport omits configured workspace credentials.
 */
public class PublicDocumentResource extends BaseResource {

    /** The only delivery channel the send-token operation supports. */
    private static final String EMAIL_CHANNEL = "email";

    /**
     * Create public-document operations with a logger.
     *
     * @param http HTTP transport
     * @param logger diagnostic logger
     */
    public PublicDocumentResource(ApiHttpClient http, Logger logger) {
        super(http, null, logger);
    }

    /**
     * Create public-document operations with no-op logging.
     *
     * @param http HTTP transport
     */
    public PublicDocumentResource(ApiHttpClient http) {
        super(http);
    }

    /**
     * {@code GET /public/documents/{documentId}} — basic info about a document, no auth required.
     * Returns the same document shape as {@link DocumentResource#details(String)}.
     *
     * <p><strong>HTTP:</strong> <code>GET /v1/public/documents/{documentId}</code>.
     * <strong>Authentication:</strong> Public (no SDK credential).</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>documentId</code> (path, required): The document ID.</li>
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
     * <p>Documented HTTP statuses:</p><ul>
     * <li>200: The public document.</li>
     * <li>404: The requested resource does not exist.</li>
     * <li>500: Unexpected server error.</li>
     * </ul>
     * <p>Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the machine-readable code when
     * the API sends one. 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param documentId document ID
     * @return public document details
     */
    public Document getBasicInfo(String documentId) {
        String id = pathSegment(documentId, "Document ID");
        return call("Failed to fetch public document info",
                () -> http.get("/public/documents/" + id),
                Document.class);
    }

    /**
     * Send a signer the document's existing signature request again by e-mail
     * ({@code PUT /public/documents/{documentId}/send-token} with {@code channel = "email"}).
     *
     * <p>Wire contract, payloads and failures: {@link #sendToken(String, String, String)}.</p>
     *
     * @param documentId target document ID
     * @param email      email address of a signer of the document who has not signed yet
     * @return the response {@code data}: {@code document}, {@code channel} and {@code recipient}
     * @throws ValidationException if the document ID is blank or the email is invalid
     */
    public Map<String, Object> sendToken(String documentId, String email) {
        return sendToken(documentId, email, EMAIL_CHANNEL);
    }

    /**
     * Send a signer the document's existing signature request again by e-mail and return the typed
     * result.
     *
     * <p>Wire contract, payloads and failures: {@link #sendToken(String, String, String)}.</p>
     *
     * @param documentId target document ID
     * @param email      email address of a signer of the document who has not signed yet
     * @return the document summary, channel and recipient the request was sent to
     * @throws ValidationException if the document ID is blank or the email is invalid
     */
    public TokenDelivery sendTokenTyped(String documentId, String email) {
        return ResponseHandler.convert(sendToken(documentId, email), TokenDelivery.class);
    }

    /**
     * Send a signer this document's signature request again, by e-mail, with its existing link and,
     * when the signer's verification method uses one, its existing verification code: nothing is
     * renewed. A 200 means the request was accepted, not that the e-mail was delivered. The document
     * must be pending signature and within its deadline, and {@code recipient} must be the e-mail of
     * a signer who has not signed yet and whose turn has come. A signer gets it through this route at
     * most once every two minutes, whoever asks; a sooner call returns 429 with {@code Retry-After}
     * ({@link com.assinafy.sdk.exceptions.ApiException#getRetryAfter()}). Only the {@code email}
     * channel is supported.
     *
     * <p><strong>HTTP:</strong> <code>PUT /v1/public/documents/{documentId}/send-token</code>.
     * <strong>Authentication:</strong> Public (no SDK credential).</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>documentId</code> (path, required): The document ID.</li>
     * </ul>
     * <p>Request body: <code>application/json</code>; both fields are required.</p>
     * <pre>{
     *   "channel": "email",
     *   "recipient": "signer@example.invalid"
     * }</pre>
     * <p>Success 200: <code>application/json</code>.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "document": {
     *       "resource": "document",
     *       "id": "615601fab04c0a3147bb1246",
     *       "name": "contract.pdf",
     *       "page_count": 1,
     *       "created_by": "Workspace owner"
     *     },
     *     "channel": "email",
     *     "recipient": "signer@example.invalid"
     *   }
     * }</pre>
     * <p>The SDK returns the <code>data</code> object as a map.</p>
     * <p>Documented HTTP statuses:</p><ul>
     * <li>200: Token sent.</li>
     * <li>400: The document is not pending signature, or its deadline has passed;
     * <code>channel</code> or <code>recipient</code> is missing or not text; <code>channel</code>
     * is not <code>email</code>; or the signer already signed, their step has not started
     * (sequential signing), or they are not notified by e-mail.</li>
     * <li>404: The document doesn't exist, or <code>recipient</code> is not one of its
     * signers.</li>
     * <li>429: The signer was sent their invitation through this route less than two minutes ago;
     * <code>Retry-After</code> gives the seconds left.</li>
     * <li>500: Unexpected server error.</li>
     * </ul>
     * <p>Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the machine-readable code when
     * the API sends one. 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param documentId target document ID
     * @param recipient  email address of a signer of the document who has not signed yet
     * @param channel    delivery channel; must be {@code email}
     * @return the response {@code data}: {@code document}, {@code channel} and {@code recipient}
     * @throws ValidationException if the document ID is blank, the channel is not {@code email}, or
     *         the recipient is not a valid email address
     */
    public Map<String, Object> sendToken(String documentId, String recipient, String channel) {
        String id = pathSegment(documentId, "Document ID");
        if (!EMAIL_CHANNEL.equals(channel)) {
            throw new ValidationException("Channel must be email");
        }
        requireEmail(recipient);
        String body = serialise(Map.of("channel", channel, "recipient", recipient));
        return callMap("Failed to send signer token",
                () -> http.put("/public/documents/" + id + "/send-token", body));
    }
}
