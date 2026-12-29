package com.assinafy.sdk.resources;

import com.assinafy.sdk.Logger;
import com.assinafy.sdk.exceptions.ValidationException;
import com.assinafy.sdk.http.ApiHttpClient;
import com.assinafy.sdk.models.FieldDefinition;
import com.assinafy.sdk.models.FieldType;
import com.assinafy.sdk.models.FieldValidationResult;
import com.assinafy.sdk.models.PaginatedResult;
import com.assinafy.sdk.request.CreateFieldRequest;
import com.assinafy.sdk.request.ListParams;
import com.assinafy.sdk.request.UpdateFieldRequest;

import java.nio.charset.Charset;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Field Definition resource — manages input field definitions used to build
 * collect-method assignments and template editor fields.
 *
 * <p>Maps to the {@code /accounts/{accountId}/fields/...} and {@code /field-types} endpoints.
 */
public class FieldResource extends BaseResource {

    private static final Charset CERTIFICATE_CHARSET = Charset.forName("windows-1252");
    private static final Pattern INVALID_LABEL = Pattern.compile(
            "(?U)^\\s|\\s$|[\\p{Cc}<>]|&(?:#[0-9]+|#[xX][0-9a-fA-F]+|[a-zA-Z][a-zA-Z0-9]+);");

    /**
     * Create field operations bound to a default account and logger.
     *
     * @param http HTTP transport
     * @param defaultAccountId default account ID
     * @param logger diagnostic logger
     */
    public FieldResource(ApiHttpClient http, String defaultAccountId, Logger logger) {
        super(http, defaultAccountId, logger);
    }

    /**
     * Create field operations bound to a default account.
     *
     * @param http HTTP transport
     * @param defaultAccountId default account ID
     */
    public FieldResource(ApiHttpClient http, String defaultAccountId) {
        super(http, defaultAccountId);
    }

    /**
     * Create a field definition ({@code POST /accounts/{accountId}/fields}). {@code type} and
     * {@code name} are required. A {@code choice} also requires {@code choices}. Returns the
     * created {@link FieldDefinition}.
     *
     * <p>Wire contract, payloads and failures: {@link #create(CreateFieldRequest, String)}.</p>
     *
     * @param request field definition to create
     * @return the created field definition
     */
    public FieldDefinition create(CreateFieldRequest request) {
        return create(request, null);
    }

    /**
     * Create a field definition in an explicit or default account.
     * A choice requires 2–20 distinct Windows-1252 labels of 1–100 characters without outer
     * whitespace, controls, angle brackets or HTML entities. Display defaults to menu.
     * Both is_required and is_active default to true. A required checkbox must be checked.
     *
     * <p><strong>HTTP:</strong> <code>POST /v1/accounts/{accountId}/fields</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * </ul>
     * <p>Request body: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "name": "Plan",
     *   "type": "choice",
     *   "choices": ["Monthly", "Annual"],
     *   "display": "radio",
     *   "is_active": true,
     *   "regex": null,
     *   "is_required": false
     * }</pre>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "resource": "field_definition",
     *     "id": "6152120297080d55bdd13197",
     *     "name": "Plan",
     *     "type": "choice",
     *     "choices": ["Monthly", "Annual"],
     *     "display": "radio",
     *     "regex": null,
     *     "is_pre_defined": false,
     *     "is_active": true,
     *     "is_required": false,
     *     "is_standard": false,
     *     "is_read_only": false,
     *     "is_visible": false
     *   }
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses:</p><ul>
     * <li>200: The created field.</li>
     * <li>404: Workspace unavailable.</li>
     * <li>400: One or more fields failed validation.</li>
     * <li>401: Missing or invalid credentials.</li>
     * <li>403: Workspace ownership and documents:write access are required.</li>
     * <li>500: Unexpected server error.</li>
     * </ul>
     * <p>Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the machine-readable code when
     * the API sends one. 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param request field definition to create
     * @param accountId explicit account ID, or {@code null} for the default
     * @return the created field definition
     */
    public FieldDefinition create(CreateFieldRequest request, String accountId) {
        return create(request, accountId, null);
    }

    /**
     * Creates a field definition with a key that makes a retry return the first one.
     * See {@link #create(CreateFieldRequest, String)} for the payload and failures. The key is sent as
     * {@code Idempotency-Key} and belongs to this user or app, workspace and route. A repeat
     * ignores the body. 404 means the field definition was deleted; 409 {@code IdempotencyKeyInUse} means the
     * first request is still running. An OAuth token without {@code documents:read} makes the API ignore the key.
     * @param request field definition to create
     * @param accountId explicit account ID, or null for the default
     * @param idempotencyKey new key per intended field definition, or null to omit it
     * @return the created field definition, or its current state on a repeat request
     * @throws ValidationException for invalid input or a blank or nonprintable key
     */
    public FieldDefinition create(CreateFieldRequest request, String accountId, String idempotencyKey) {
        String id = pathSegment(accountId(accountId), "Account ID");
        SigningRules.validateIdempotencyKey(idempotencyKey);
        if (request == null) throw new ValidationException("Field definition is required");
        requireId(request.getType(), "Field type");
        requireText(request.getName(), "Field name", 255);
        if ("choice".equals(request.getType()) && request.getChoices() == null) {
            throw new ValidationException("A choice field requires choices");
        }
        validateField(request.getType(), request.getRegex(), request.getChoices(), request.getDisplay());
        String body = serialise(request);
        return call("Failed to create field definition",
                () -> http.post("/accounts/" + id + "/fields", body, idempotencyKey),
                FieldDefinition.class);
    }

    /**
     * List field definitions for the default account.
     *
     * <p>Wire contract, payloads and failures: {@link #list(ListParams, String)}.</p>
     *
     * @return paginated field definitions
     */
    public PaginatedResult<FieldDefinition> list() {
        return list(new ListParams(), null);
    }

    /**
     * List field definitions for the default account.
     *
     * <p>Wire contract, payloads and failures: {@link #list(ListParams, String)}.</p>
     *
     * @param params paging and filter options; {@code null} sends no query parameters
     * @return paginated field definitions
     */
    public PaginatedResult<FieldDefinition> list(ListParams params) {
        return list(params, null);
    }

    /**
     * List field definitions ({@code GET /accounts/{accountId}/fields}).
     *
     * <p><strong>HTTP:</strong> <code>GET /v1/accounts/{accountId}/fields</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>include_inactive</code> (query, optional): Include inactive field definitions.</li>
     * <li><code>include_standard</code> (query, optional): Include standard field types (signature, initial, signatureDate).</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": [
     *     {
     *       "resource": "field_definition",
     *       "id": "6152120297080d55bdd13197",
     *       "name": "Signature",
     *       "type": "signature",
     *       "regex": null,
     *       "is_pre_defined": false,
     *       "is_active": false,
     *       "is_required": false,
     *       "is_standard": false,
     *       "is_read_only": false,
     *       "is_visible": false
     *     }
     *   ]
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses:</p><ul>
     * <li>200: Field definitions.</li>
     * <li>404: Workspace unavailable.</li>
     * <li>401: Missing or invalid credentials.</li>
     * <li>403: Insufficient scope or workspace access.</li>
     * <li>500: Unexpected server error.</li>
     * </ul>
     * <p>Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the machine-readable code when
     * the API sends one. 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param params paging and filter options; {@code null} sends no query parameters
     * @param accountId explicit account ID, or {@code null} for the default
     * @return paginated field definitions
     */
    public PaginatedResult<FieldDefinition> list(ListParams params, String accountId) {
        String id = pathSegment(accountId(accountId), "Account ID");
        Map<String, Object> queryParams = params != null ? params.toQueryParams() : Map.of();
        return callList("Failed to list field definitions",
                () -> http.get("/accounts/" + id + "/fields", queryParams),
                FieldDefinition.class);
    }

    /**
     * Fetch a field definition by ID from the default account.
     *
     * <p>Wire contract, payloads and failures: {@link #get(String, String)}.</p>
     *
     * @param fieldId field definition ID
     * @return the field definition
     */
    public FieldDefinition get(String fieldId) {
        return get(fieldId, null);
    }

    /**
     * Fetch a field definition ({@code GET /accounts/{accountId}/fields/{fieldId}}).
     *
     * <p><strong>HTTP:</strong> <code>GET /v1/accounts/{accountId}/fields/{fieldId}</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>fieldId</code> (path, required): The field ID.</li>
     * </ul>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "resource": "field_definition",
     *     "id": "6152120297080d55bdd13197",
     *     "name": "Plan",
     *     "type": "choice",
     *     "choices": ["Monthly", "Annual"],
     *     "display": "radio",
     *     "regex": null,
     *     "is_pre_defined": false,
     *     "is_active": true,
     *     "is_required": false,
     *     "is_standard": false,
     *     "is_read_only": false,
     *     "is_visible": false
     *   }
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses:</p><ul>
     * <li>200: The field.</li>
     * <li>401: Missing or invalid credentials.</li>
     * <li>403: Insufficient scope or workspace access.</li>
     * <li>404: The requested resource does not exist.</li>
     * <li>500: Unexpected server error.</li>
     * </ul>
     * <p>Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the machine-readable code when
     * the API sends one. 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param fieldId field definition ID
     * @param accountId explicit account ID, or {@code null} for the default
     * @return the field definition
     */
    public FieldDefinition get(String fieldId, String accountId) {
        String id = pathSegment(accountId(accountId), "Account ID");
        String fid = pathSegment(fieldId, "Field ID");
        return call("Failed to fetch field definition",
                () -> http.get("/accounts/" + id + "/fields/" + fid),
                FieldDefinition.class);
    }

    /**
     * Update a field definition ({@code PUT /accounts/{accountId}/fields/{fieldId}}) and return the
     * updated {@link FieldDefinition}.
     *
     * <p>Wire contract, payloads and failures: {@link #update(String, UpdateFieldRequest, String)}.</p>
     *
     * @param fieldId field definition ID
     * @param request fields to update
     * @return the updated field definition
     */
    public FieldDefinition update(String fieldId, UpdateFieldRequest request) {
        return update(fieldId, request, null);
    }

    /**
     * Update only the supplied fields. For a choice, an explicit null display restores the
     * menu. Existing assignments keep their original choices and use the current display.
     * A placed field cannot switch into or out of choice or checkbox. Only is_active can
     * change on a predefined field, and standard fields cannot be edited.
     *
     * <p><strong>HTTP:</strong> <code>PUT /v1/accounts/{accountId}/fields/{fieldId}</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>fieldId</code> (path, required): The field ID.</li>
     * </ul>
     * <p>Request body: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "name": "Plan",
     *   "type": "choice",
     *   "choices": ["Monthly", "Annual"],
     *   "display": "radio",
     *   "is_required": false,
     *   "is_active": true
     * }</pre>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "resource": "field_definition",
     *     "id": "6152120297080d55bdd13197",
     *     "name": "Plan",
     *     "type": "choice",
     *     "choices": ["Monthly", "Annual"],
     *     "display": "radio",
     *     "regex": null,
     *     "is_pre_defined": false,
     *     "is_active": true,
     *     "is_required": false,
     *     "is_standard": false,
     *     "is_read_only": false,
     *     "is_visible": false
     *   }
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses:</p><ul>
     * <li>200: The updated field.</li>
     * <li>400: Invalid properties, standard field or incompatible type change.</li>
     * <li>401: Missing or invalid credentials.</li>
     * <li>403: Workspace ownership and documents:write access are required.</li>
     * <li>404: The requested resource does not exist.</li>
     * <li>500: Unexpected server error.</li>
     * </ul>
     * <p>Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the machine-readable code when
     * the API sends one. 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param fieldId field definition ID
     * @param request fields to update
     * @param accountId explicit account ID, or {@code null} for the default
     * @return the updated field definition
     */
    public FieldDefinition update(String fieldId, UpdateFieldRequest request, String accountId) {
        String id = pathSegment(accountId(accountId), "Account ID");
        String fid = pathSegment(fieldId, "Field ID");
        if (request == null) throw new ValidationException("Field update is required");
        if (request.getName() != null) requireText(request.getName(), "Field name", 255);
        validateField(request.getType(), request.getRegex(), request.getChoices(), request.getDisplay());
        Map<String, Object> changes = toMap(request);
        if (request.hasDisplay()) changes.put("display", request.getDisplay());
        String body = serialise(changes);
        return call("Failed to update field definition",
                () -> http.put("/accounts/" + id + "/fields/" + fid, body),
                FieldDefinition.class);
    }

    private static void validateField(String type, String regex, List<String> choices, String display) {
        if (type != null && (type.isBlank() || List.of("signature", "initial", "signatureDate").contains(type))) {
            throw new ValidationException("Use a nonstandard field type from listTypes()");
        }
        if (regex != null && regex.codePointCount(0, regex.length()) > 255) {
            throw new ValidationException("Field regex cannot exceed 255 characters");
        }
        if (display != null && !display.equals("menu") && !display.equals("radio")) {
            throw new ValidationException("Choice display must be menu or radio");
        }
        if (choices == null) return;
        if (choices.size() < 2 || choices.size() > 20 || new HashSet<>(choices).size() != choices.size()) {
            throw new ValidationException("Provide 2 to 20 distinct choices");
        }
        var encoder = CERTIFICATE_CHARSET.newEncoder();
        for (String label : choices) {
            if (label == null || label.isEmpty() || label.length() > 100
                    || INVALID_LABEL.matcher(label).find() || !encoder.canEncode(label)) {
                throw new ValidationException("Choices require 1 to 100 plain Windows-1252 characters without outer spaces");
            }
        }
    }

    /**
     * Delete a field definition from the default account.
     *
     * <p>Wire contract, payloads and failures: {@link #delete(String, String)}.</p>
     *
     * @param fieldId field definition ID
     */
    public void delete(String fieldId) {
        delete(fieldId, null);
    }

    /**
     * Delete a field definition ({@code DELETE /accounts/{accountId}/fields/{fieldId}}).
     *
     * <p><strong>HTTP:</strong> <code>DELETE /v1/accounts/{accountId}/fields/{fieldId}</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>fieldId</code> (path, required): The field ID.</li>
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
     * <p>Documented HTTP statuses:</p><ul>
     * <li>200: Field deleted.</li>
     * <li>401: Missing or invalid credentials.</li>
     * <li>403: Insufficient scope or workspace access.</li>
     * <li>404: The requested resource does not exist.</li>
     * <li>500: Unexpected server error.</li>
     * </ul>
     * <p>Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the machine-readable code when
     * the API sends one. 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param fieldId field definition ID
     * @param accountId explicit account ID, or {@code null} for the default
     */
    public void delete(String fieldId, String accountId) {
        String id = pathSegment(accountId(accountId), "Account ID");
        String fid = pathSegment(fieldId, "Field ID");
        callVoid("Failed to delete field definition",
                () -> http.delete("/accounts/" + id + "/fields/" + fid));
    }

    /**
     * Validate a single value against a field definition as a signer, authenticated by the
     * signer access code alone.
     *
     * <p>Wire contract, payloads and failures: {@link #validate(String, Object, String, String)}.</p>
     *
     * @param fieldId field definition ID
     * @param value value to validate; may be {@code null}
     * @param signerAccessCode signer query credential; required
     * @return validation result
     * @throws ValidationException if the field ID or access code is blank
     */
    public FieldValidationResult validate(String fieldId, Object value, String signerAccessCode) {
        return validate(fieldId, value, signerAccessCode, null);
    }

    /**
     * Validate one value in an explicit or default account as a signer. The request carries only
     * the {@code signer-access-code} query parameter, never the workspace API key or bearer token;
     * use {@link #validateAsWorkspace(String, Object, String)} for workspace access.
     *
     * <p><strong>HTTP:</strong> <code>POST /v1/accounts/{accountId}/fields/{fieldId}/validate</code>.
     * <strong>Authentication:</strong> <code>signer-access-code</code> query credential.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>fieldId</code> (path, required): The field ID.</li>
     * <li><code>signer-access-code</code> (query, required): The signer access code.</li>
     * </ul>
     * <p>Request body: <code>application/json</code>; <code>value</code> is required.</p>
     * <pre>{
     *   "value": "400.676.228-36"
     * }</pre>
     * <p>Success 200: <code>application/json</code>.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": {
     *     "type": "cpf",
     *     "success": true,
     *     "error_message": ""
     *   }
     * }</pre>
     * <p>The SDK unwraps the envelope and returns <code>data</code>.</p>
     * <p>Documented HTTP statuses:</p><ul>
     * <li>200: Validation result.</li>
     * <li>400: <code>value</code> is missing, or the signer's step has not started yet (sequential
     * signing).</li>
     * <li>401: Missing or invalid credentials.</li>
     * <li>403: With a user's token or key, a deactivated membership, a role or an OAuth scope
     * refuses it.</li>
     * <li>404: The field is not one of the workspace, or the workspace does not exist.</li>
     * <li>410: With a signer's access code: the code is closed.</li>
     * <li>500: Unexpected server error.</li>
     * </ul>
     * <p>Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the machine-readable code when
     * the API sends one. 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param fieldId field definition ID
     * @param value value to validate; may be {@code null}
     * @param signerAccessCode signer query credential; required
     * @param accountId explicit account ID, or {@code null} for the default
     * @return validation result
     * @throws ValidationException if the field ID, account ID or access code is blank
     */
    public FieldValidationResult validate(String fieldId, Object value, String signerAccessCode, String accountId) {
        requireId(signerAccessCode, "Signer access code");
        return validateValue(withAccessCode(validatePath(fieldId, accountId), signerAccessCode), value);
    }

    /**
     * Validate a single value in the default account with the workspace API key or bearer token.
     *
     * <p>Wire contract, payloads and failures: {@link #validateAsWorkspace(String, Object, String)}.</p>
     *
     * @param fieldId field definition ID
     * @param value value to validate; may be {@code null}
     * @return validation result
     * @throws ValidationException if the field ID is blank or no account ID is available
     */
    public FieldValidationResult validateAsWorkspace(String fieldId, Object value) {
        return validateAsWorkspace(fieldId, value, null);
    }

    /**
     * Validate one value in an explicit or default account with the workspace API key or bearer
     * token.
     *
     * <p><strong>HTTP:</strong> <code>POST /v1/accounts/{accountId}/fields/{fieldId}/validate</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Request body, response and statuses are the same as
     * {@link #validate(String, Object, String, String)}, without the access code.</p>
     *
     * @param fieldId field definition ID
     * @param value value to validate; may be {@code null}
     * @param accountId explicit account ID, or {@code null} for the default
     * @return validation result
     * @throws ValidationException if the field ID is blank or no account ID is available
     */
    public FieldValidationResult validateAsWorkspace(String fieldId, Object value, String accountId) {
        return validateValue(validatePath(fieldId, accountId), value);
    }

    private String validatePath(String fieldId, String accountId) {
        String id = pathSegment(accountId(accountId), "Account ID");
        return "/accounts/" + id + "/fields/" + pathSegment(fieldId, "Field ID") + "/validate";
    }

    private FieldValidationResult validateValue(String path, Object value) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("value", value);
        String body = serialise(payload);
        return call("Failed to validate field", () -> http.post(path, body), FieldValidationResult.class);
    }

    /**
     * Validate multiple values in one round-trip as a signer. {@code entries} is the list of
     * {@code {field_id, value}} objects to validate.
     *
     * <p>Wire contract, payloads and failures: {@link #validateMultiple(List, String, String)}.</p>
     *
     * @param entries field IDs and values; {@code null} sends an empty array
     * @param signerAccessCode signer query credential; required
     * @return one result per submitted field
     * @throws ValidationException if the access code is blank or an entry is malformed
     */
    public List<FieldValidationResult> validateMultiple(List<Map<String, Object>> entries, String signerAccessCode) {
        return validateMultiple(entries, signerAccessCode, null);
    }

    /**
     * Validate multiple values in an explicit or default account as a signer. The request carries
     * only the {@code signer-access-code} query parameter, never the workspace API key or bearer
     * token; use {@link #validateMultipleAsWorkspace(List, String)} for workspace access.
     *
     * <p><strong>HTTP:</strong> <code>POST /v1/accounts/{accountId}/fields/validate-multiple</code>.
     * <strong>Authentication:</strong> <code>signer-access-code</code> query credential.</p>
     * <p>Wire parameters:</p><ul>
     * <li><code>accountId</code> (path, required): Workspace account ID.</li>
     * <li><code>signer-access-code</code> (query, required): The signer access code.</li>
     * </ul>
     * <p>Request body: <code>application/json</code> array; every item requires
     * <code>field_id</code> and <code>value</code>.</p>
     * <pre>[
     *   {
     *     "field_id": "63488ffb7adf435aba319787",
     *     "value": "1111111111111"
     *   }
     * ]</pre>
     * <p>Success 200: <code>application/json</code>.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": [
     *     {
     *       "field_id": "63488ffb7adf435aba319787",
     *       "type": "cpf",
     *       "success": false,
     *       "error_message": "Invalid CPF."
     *     }
     *   ]
     * }</pre>
     * <p>The SDK unwraps the envelope and returns <code>data</code>.</p>
     * <p>Documented HTTP statuses:</p><ul>
     * <li>200: Validation results.</li>
     * <li>400: <code>value</code> is missing, or the signer's step has not started yet (sequential
     * signing).</li>
     * <li>401: Missing or invalid credentials.</li>
     * <li>403: With a user's token or key, a deactivated membership, a role or an OAuth scope
     * refuses it.</li>
     * <li>404: The field is not one of the workspace, or the workspace does not exist.</li>
     * <li>410: With a signer's access code: the code is closed.</li>
     * <li>500: Unexpected server error.</li>
     * </ul>
     * <p>Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the machine-readable code when
     * the API sends one. 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @param entries field IDs and values; {@code null} sends an empty array
     * @param signerAccessCode signer query credential; required
     * @param accountId explicit account ID, or {@code null} for the default
     * @return one result per submitted field
     * @throws ValidationException if the account ID or access code is blank, or an entry lacks a
     *         {@code field_id} or {@code value}
     */
    public List<FieldValidationResult> validateMultiple(List<Map<String, Object>> entries, String signerAccessCode, String accountId) {
        requireId(signerAccessCode, "Signer access code");
        return validateEntries(withAccessCode(validateMultiplePath(accountId), signerAccessCode), entries);
    }

    /**
     * Validate multiple values in the default account with the workspace API key or bearer token.
     *
     * <p>Wire contract, payloads and failures: {@link #validateMultipleAsWorkspace(List, String)}.</p>
     *
     * @param entries field IDs and values; {@code null} sends an empty array
     * @return one result per submitted field
     * @throws ValidationException if no account ID is available or an entry is malformed
     */
    public List<FieldValidationResult> validateMultipleAsWorkspace(List<Map<String, Object>> entries) {
        return validateMultipleAsWorkspace(entries, null);
    }

    /**
     * Validate multiple values in an explicit or default account with the workspace API key or
     * bearer token.
     *
     * <p><strong>HTTP:</strong> <code>POST /v1/accounts/{accountId}/fields/validate-multiple</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Request body, response and statuses are the same as
     * {@link #validateMultiple(List, String, String)}, without the access code.</p>
     *
     * @param entries field IDs and values; {@code null} sends an empty array
     * @param accountId explicit account ID, or {@code null} for the default
     * @return one result per submitted field
     * @throws ValidationException if no account ID is available, or an entry lacks a
     *         {@code field_id} or {@code value}
     */
    public List<FieldValidationResult> validateMultipleAsWorkspace(List<Map<String, Object>> entries, String accountId) {
        return validateEntries(validateMultiplePath(accountId), entries);
    }

    private String validateMultiplePath(String accountId) {
        return "/accounts/" + pathSegment(accountId(accountId), "Account ID") + "/fields/validate-multiple";
    }

    private List<FieldValidationResult> validateEntries(String path, List<Map<String, Object>> entries) {
        List<Map<String, Object>> items = entries != null ? entries : List.of();
        for (Map<String, Object> entry : items) {
            if (entry == null || !(entry.get("field_id") instanceof String fieldId) || fieldId.isBlank()
                    || !entry.containsKey("value")) {
                throw new ValidationException("Every entry requires a field_id and a value");
            }
        }
        String body = serialise(items);
        return callList("Failed to validate fields", () -> http.post(path, body),
                FieldValidationResult.class).getData();
    }

    /**
     * List supported input types ({@code /field-types}). Workspace-independent.
     *
     * <p><strong>HTTP:</strong> <code>GET /v1/field-types</code>.
     * <strong>Authentication:</strong> Bearer token or <code>X-Api-Key</code>.</p>
     * <p>Request body: none.</p>
     * <p>Success 200: <code>application/json</code>. Illustrative payload with the documented fields;
     * optional fields may be absent or null.</p>
     * <pre>{
     *   "status": 200,
     *   "message": "",
     *   "data": [
     *     {
     *       "type": "cpf",
     *       "name": "CPF"
     *     }
     *   ]
     * }</pre>
     * <p>The SDK unwraps JSON envelopes to their <code>data</code> value; OAuth responses remain flat.
     * Void methods discard a success payload. Binary methods return the bytes directly.</p>
     * <p>Documented HTTP statuses:</p><ul>
     * <li>200: Field types.</li>
     * <li>401: Missing or invalid credentials.</li>
     * <li>403: Insufficient scope or workspace access.</li>
     * <li>500: Unexpected server error.</li>
     * </ul>
     * <p>Non-2xx HTTP or numeric envelope statuses raise <code>ApiException</code>; {@link
     * com.assinafy.sdk.exceptions.ApiException#getCode()} returns the machine-readable code when
     * the API sends one. 401/403 raise <code>AuthenticationException</code>, 429 raises
     * <code>RateLimitException</code>, and I/O failures raise <code>NetworkException</code>.
     * Invalid local arguments raise <code>ValidationException</code> before a request.</p>
     *
     * @return supported field types
     */
    public List<FieldType> listTypes() {
        return callList("Failed to list field types",
                () -> http.get("/field-types"),
                FieldType.class).getData();
    }
}
