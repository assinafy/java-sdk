package com.assinafy.sdk.resources;

import com.assinafy.sdk.Logger;
import com.assinafy.sdk.exceptions.ValidationException;
import com.assinafy.sdk.http.ApiHttpClient;
import com.assinafy.sdk.models.DocumentRetention;
import com.assinafy.sdk.models.DocumentRetentionSetting;
import com.assinafy.sdk.models.HiddenDocument;
import com.assinafy.sdk.models.PaginatedResult;
import com.assinafy.sdk.request.ListParams;

import java.util.Collections;
import java.util.Map;
import java.util.Set;

/**
 * Owner-only document retention. Use an owner's API key. Marketplace OAuth is refused.
 * Listing and restoring hidden documents work on any plan. Other operations require
 * an eligible paid Pro or Enterprise plan or Enterprise contract.
 *
 * <p>Methods unwrap HTTP 200 {@code {"status":200,"message":"","data":...}}.
 * Invalid arguments raise {@link ValidationException} before sending. HTTP 401 means
 * invalid credentials, 403 insufficient access or plan, 404 a missing workspace or
 * document and 500 a server error.</p>
 */
public final class RetentionResource extends BaseResource {
    private static final Set<String> PERIODS = Set.of("P3M", "P6M", "P12M", "P24M", "P60M");

    /**
     * Creates document retention operations.
     * @param http API transport
     * @param defaultAccountId default workspace ID
     * @param logger diagnostic logger
     */
    public RetentionResource(ApiHttpClient http, String defaultAccountId, Logger logger) {
        super(http, defaultAccountId, logger);
    }

    /** Reads the default workspace setting via {@link #getPeriod(String)}.
     * @return current retention setting
     */
    public DocumentRetentionSetting getPeriod() {
        return getPeriod(null);
    }

    /**
     * GET /v1/accounts/{accountId}/document-retention without a body.
     * @param accountId workspace ID or null for the default
     * @return {@code {"period":"P12M"}} or {@code {"period":null}} when disabled
     */
    public DocumentRetentionSetting getPeriod(String accountId) {
        return call("Failed to read retention period", () -> http.get(workspacePath(accountId)),
                DocumentRetentionSetting.class);
    }

    /** Changes the default workspace setting via {@link #setPeriod(String, String)}.
     * @param period calendar period or null to disable new notices
     * @return saved setting
     */
    public DocumentRetentionSetting setPeriod(String period) {
        return setPeriod(period, null);
    }

    /**
     * PUT /v1/accounts/{accountId}/document-retention with {@code {"period":"P6M"}}
     * or {@code {"period":null}}. Applies to existing finished documents too. Owners
     * receive seven days' notice before hiding. Erasure follows 30 days later. Changing
     * the period withdraws notices but does not protect already hidden documents.
     * @param period P3M, P6M, P12M, P24M, P60M or null to disable new notices
     * @param accountId workspace ID or null for the default
     * @return saved setting in the same shape as the request
     * @throws ValidationException for an unsupported period (HTTP 400 on the API)
     */
    public DocumentRetentionSetting setPeriod(String period, String accountId) {
        if (period != null && !PERIODS.contains(period)) {
            throw new ValidationException("Retention period must be P3M, P6M, P12M, P24M, P60M or null");
        }
        String body = serialise(Collections.singletonMap("period", period));
        return call("Failed to set retention period", () -> http.put(workspacePath(accountId), body),
                DocumentRetentionSetting.class);
    }

    /**
     * GET /v1/documents/{documentId}/retention without a body.
     * @param documentId document ID
     * @return {@code {"deletes_on":"2027-01-08","kept":false}} with a null date before notice
     */
    public DocumentRetention get(String documentId) {
        return call("Failed to read document retention", () -> http.get(documentPath(documentId)),
                DocumentRetention.class);
    }

    /**
     * PUT /v1/documents/{documentId}/retention/keep without a body. Permanently exempts
     * the document and cancels any announced hiding. Repeating the request has no effect.
     * @param documentId document ID
     * @return {@code {"deletes_on":null,"kept":true}}
     */
    public DocumentRetention keep(String documentId) {
        return call("Failed to keep document", () -> http.put(documentPath(documentId) + "/keep", null),
                DocumentRetention.class);
    }

    /** Lists the first page via {@link #listHidden(ListParams, String)}.
     * @return restorable documents in the default workspace
     */
    public PaginatedResult<HiddenDocument> listHidden() {
        return listHidden(null);
    }

    /** Lists default workspace documents via {@link #listHidden(ListParams, String)}.
     * @param params pagination or null for defaults
     * @return restorable documents
     */
    public PaginatedResult<HiddenDocument> listHidden(ListParams params) {
        return listHidden(params, null);
    }

    /**
     * GET /v1/accounts/{accountId}/document-retention/hidden without a body.
     * Most recently hidden first, with X-Pagination headers.
     * @param params page (from 1) and per-page (1–100, default 20), or null for defaults
     * @param accountId workspace ID or null for the default
     * @return a page of {@code [{"id":"d","name":null,"hidden_on":"2027-01-08","erases_on":"2027-02-07"}]}
     */
    public PaginatedResult<HiddenDocument> listHidden(ListParams params, String accountId) {
        Map<String, Object> query = params == null ? Map.of() : params.toQueryParams();
        if (!Set.of("page", "per-page").containsAll(query.keySet())) {
            throw new ValidationException("Only page and per-page are supported for hidden documents");
        }
        return callList("Failed to list hidden documents",
                () -> http.get(workspacePath(accountId) + "/hidden", query), HiddenDocument.class);
    }

    /** Restores in the default workspace via {@link #restore(String, String)}.
     * @param documentId document ID
     * @return current retention state
     */
    public DocumentRetention restore(String documentId) {
        return restore(documentId, null);
    }

    /**
     * PUT /v1/accounts/{accountId}/document-retention/hidden/{documentId}/restore without
     * a body. Restores the document to its original team and permanently exempts it.
     * Visible documents are unchanged. Manual deletions return 404 and erasure in progress
     * or completed returns 410.
     * @param documentId document ID
     * @param accountId workspace ID or null for the default
     * @return current state, e.g. {@code {"deletes_on":null,"kept":true}} after restoration
     */
    public DocumentRetention restore(String documentId, String accountId) {
        String path = workspacePath(accountId) + "/hidden/" + pathSegment(documentId, "Document ID") + "/restore";
        return call("Failed to restore document", () -> http.put(path, null), DocumentRetention.class);
    }

    private String workspacePath(String account) {
        return "/accounts/" + pathSegment(accountId(account), "Account ID") + "/document-retention";
    }

    private String documentPath(String documentId) {
        return "/documents/" + pathSegment(documentId, "Document ID") + "/retention";
    }
}
