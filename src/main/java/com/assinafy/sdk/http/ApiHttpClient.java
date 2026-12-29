package com.assinafy.sdk.http;

import java.io.IOException;
import java.util.Map;

/** Low-level HTTP transport used by SDK resources. Paths are relative to the configured base URL. */
public interface ApiHttpClient {

    /**
     * Send a GET request.
     *
     * @param path relative request path
     * @return raw status, body, and headers
     * @throws IOException if the transport cannot complete the request
     */
    HttpRawResponse get(String path) throws IOException;

    /**
     * Send a GET request with query parameters; {@code null} values are omitted.
     *
     * @param path relative request path
     * @param queryParams query parameter names and values, or {@code null}
     * @return raw status, body, and headers
     * @throws IOException if the transport cannot complete the request
     */
    HttpRawResponse get(String path, Map<String, Object> queryParams) throws IOException;

    /**
     * Send a JSON POST request.
     *
     * @param path relative request path
     * @param jsonBody serialized JSON body; {@code null} sends an empty body
     * @return raw status, body, and headers
     * @throws IOException if the transport cannot complete the request
     */
    HttpRawResponse post(String path, String jsonBody) throws IOException;

    /**
     * Posts JSON with an optional idempotency key. Custom transports must override this method
     * to support keys; the default never silently drops a key.
     * @param path relative API path
     * @param jsonBody JSON body
     * @param idempotencyKey case-sensitive key, or null for an ordinary POST
     * @return raw response
     * @throws IOException on transport failure
     * @throws UnsupportedOperationException if a custom transport does not support keys
     */
    default HttpRawResponse post(String path, String jsonBody, String idempotencyKey) throws IOException {
        if (idempotencyKey != null) throw new UnsupportedOperationException("Transport does not support idempotency keys");
        return post(path, jsonBody);
    }

    /**
     * Upload a PDF, DOC, DOCX or ODT document as multipart form data; infer its media type from the file name.
     *
     * @param path relative request path
     * @param fileName file name reported in the multipart upload
     * @param fileData document bytes
     * @param name document name; {@code null} uses {@code fileName}
     * @param metadata optional serialized metadata field
     * @return raw status, body, and headers
     * @throws IOException if the transport cannot complete the request
     */
    HttpRawResponse postMultipart(String path, String fileName, byte[] fileData, String name, String metadata) throws IOException;

    /**
     * Uploads a document with optional team visibility. A transport must never drop a requested team.
     * @param path relative request path
     * @param fileName uploaded file name
     * @param fileData document bytes
     * @param name display name
     * @param metadata serialized metadata or null
     * @param teamId team ID for the multipart team_id field or null
     * @return raw HTTP response
     * @throws IOException on transport failure
     * @throws UnsupportedOperationException if the transport cannot file under a requested team
     */
    default HttpRawResponse postMultipart(String path, String fileName, byte[] fileData, String name,
                                          String metadata, String teamId) throws IOException {
        if (teamId != null) throw new UnsupportedOperationException("Transport does not support team uploads");
        return postMultipart(path, fileName, fileData, name, metadata);
    }

    /**
     * Uploads a document with an optional team and idempotency key. Custom transports must
     * override this method to support keys; the default never silently drops a key.
     * @param path relative API path
     * @param fileName file name reported in the multipart upload
     * @param fileData document bytes
     * @param name document name; null uses the file name
     * @param metadata optional serialized metadata field
     * @param teamId destination team, or null for the whole workspace
     * @param idempotencyKey case-sensitive key, or null for an ordinary upload
     * @return raw response
     * @throws IOException on transport failure
     * @throws UnsupportedOperationException if a custom transport does not support keys or teams
     */
    default HttpRawResponse postMultipart(String path, String fileName, byte[] fileData, String name,
                                          String metadata, String teamId, String idempotencyKey) throws IOException {
        if (idempotencyKey != null) throw new UnsupportedOperationException("Transport does not support idempotency keys");
        return postMultipart(path, fileName, fileData, name, metadata, teamId);
    }

    /**
     * Upload one file as multipart form data.
     *
     * @param path relative request path
     * @param partName multipart form field name
     * @param fileName uploaded file name
     * @param data file bytes
     * @param contentType file media type, or {@code null} when unspecified
     * @return raw status, body, and headers
     * @throws IOException if the transport cannot complete the request
     */
    HttpRawResponse postFile(String path, String partName, String fileName, byte[] data, String contentType) throws IOException;

    /**
     * Send a JSON PUT request.
     *
     * @param path relative request path
     * @param jsonBody serialized JSON body; {@code null} sends an empty body
     * @return raw status, body, and headers
     * @throws IOException if the transport cannot complete the request
     */
    HttpRawResponse put(String path, String jsonBody) throws IOException;

    /**
     * Send a JSON PATCH request.
     *
     * @param path relative request path
     * @param jsonBody serialized JSON body; {@code null} sends an empty body
     * @return raw status, body, and headers
     * @throws IOException if the transport cannot complete the request
     */
    HttpRawResponse patch(String path, String jsonBody) throws IOException;

    /**
     * Send a DELETE request without a body.
     *
     * @param path relative request path
     * @return raw status, body, and headers
     * @throws IOException if the transport cannot complete the request
     */
    HttpRawResponse delete(String path) throws IOException;

    /**
     * Send a DELETE request with an optional JSON body.
     *
     * @param path relative request path
     * @param jsonBody serialized JSON body, or {@code null} for no body
     * @return raw status, body, and headers
     * @throws IOException if the transport cannot complete the request
     */
    HttpRawResponse delete(String path, String jsonBody) throws IOException;

    /**
     * Download binary response bytes using the transport's default accepted media types.
     *
     * @param path relative request path
     * @return response body bytes
     * @throws IOException if the transport cannot complete or read the request
     */
    byte[] getBinary(String path) throws IOException;

    /**
     * Download bytes while requesting a specific response media type.
     *
     * @param path relative request path
     * @param acceptMediaType value for the HTTP {@code Accept} header
     * @return response body bytes
     * @throws IOException if the transport cannot complete or read the request
     */
    default byte[] getBinary(String path, String acceptMediaType) throws IOException {
        return getBinary(path);
    }

    /**
     * Upload raw signature-image bytes.
     *
     * @param path relative request path
     * @param imageData PNG or JPEG image bytes
     * @return raw status, body, and headers
     * @throws IOException if the transport cannot complete the request
     */
    HttpRawResponse postSignature(String path, byte[] imageData) throws IOException;
}
