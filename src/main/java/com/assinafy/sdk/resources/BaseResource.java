package com.assinafy.sdk.resources;

import com.assinafy.sdk.Logger;
import com.assinafy.sdk.NoOpLogger;
import com.assinafy.sdk.exceptions.ApiException;
import com.assinafy.sdk.exceptions.AssinafyException;
import com.assinafy.sdk.exceptions.ValidationException;
import com.assinafy.sdk.http.ApiHttpClient;
import com.assinafy.sdk.http.HttpRawResponse;
import com.assinafy.sdk.http.ThrowingSupplier;
import com.assinafy.sdk.models.PaginatedResult;
import com.assinafy.sdk.models.enums.DocumentArtifactName;
import com.assinafy.sdk.request.ApproverReference;
import com.assinafy.sdk.util.ResponseHandler;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/** Shared validation, serialization, account resolution, and response handling for API resources. */
public abstract class BaseResource {

    private static final char[] HEX = "0123456789ABCDEF".toCharArray();
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern E164_PHONE = Pattern.compile("^\\+[1-9]\\d{1,14}$");

    /** HTTP transport used by this resource. */
    protected final ApiHttpClient http;
    /** Default account used when an operation does not receive an explicit account. */
    protected final String defaultAccountId;
    /** Diagnostic logger. */
    protected final Logger logger;

    /**
     * Initialize shared resource dependencies.
     *
     * @param http HTTP transport
     * @param defaultAccountId optional default account ID
     * @param logger diagnostic logger; {@code null} selects the no-op logger
     * @throws NullPointerException if {@code http} is {@code null}
     */
    protected BaseResource(ApiHttpClient http, String defaultAccountId, Logger logger) {
        this.http = Objects.requireNonNull(http, "http");
        this.defaultAccountId = defaultAccountId;
        this.logger = logger != null ? logger : NoOpLogger.INSTANCE;
    }

    /**
     * Initialize a resource with the no-op logger.
     *
     * @param http HTTP transport
     * @param defaultAccountId optional default account ID
     * @throws NullPointerException if {@code http} is {@code null}
     */
    protected BaseResource(ApiHttpClient http, String defaultAccountId) {
        this(http, defaultAccountId, NoOpLogger.INSTANCE);
    }

    /**
     * Initialize an account-independent resource with the no-op logger.
     *
     * @param http HTTP transport
     * @throws NullPointerException if {@code http} is {@code null}
     */
    protected BaseResource(ApiHttpClient http) {
        this(http, null, NoOpLogger.INSTANCE);
    }

    /**
     * Resolve an explicit account ID, falling back to this resource's default.
     *
     * @param explicit optional explicit account ID
     * @return the resolved nonblank account ID
     * @throws ValidationException if neither value supplies an account ID
     */
    protected String accountId(String explicit) {
        String id = explicit != null ? explicit : defaultAccountId;
        if (id == null || id.isBlank()) {
            throw new ValidationException(
                    "Account ID is required. Provide it as a parameter or set a default in the client."
            );
        }
        return id;
    }

    /**
     * Require a nonblank identifier or token.
     *
     * @param value value to validate
     * @param name field name used in validation errors
     * @return the validated value
     * @throws ValidationException if the value is null or blank
     */
    protected static String requireId(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(name + " is required");
        }
        return value;
    }

    /**
     * Require nonblank text within the API's Unicode character limit.
     *
     * @param value text to validate
     * @param name field name used in validation errors
     * @param maximum maximum number of Unicode code points
     * @return validated text
     * @throws ValidationException if the text is blank or too long
     */
    protected static String requireText(String value, String name, int maximum) {
        requireId(value, name);
        if (value.codePointCount(0, value.length()) > maximum) {
            throw new ValidationException(name + " must be at most " + maximum + " characters");
        }
        return value;
    }

    /**
     * Require a syntactically valid email address.
     *
     * @param value email address to validate
     * @return the validated address
     * @throws ValidationException if the address is invalid
     */
    public static String requireEmail(String value) {
        if (value == null || value.length() > 254 || !EMAIL.matcher(value).matches()) {
            throw new ValidationException("Invalid email address");
        }
        return value;
    }

    /**
     * Require an E.164 phone number: {@code +}, a nonzero country-code digit, and at most 15 digits.
     *
     * @param value phone number to validate
     * @return the validated phone number
     * @throws ValidationException if the number is not in E.164 form
     */
    public static String requireWhatsappPhoneNumber(String value) {
        if (value == null || !E164_PHONE.matcher(value).matches()) {
            throw new ValidationException("WhatsApp phone number must use E.164 format");
        }
        return value;
    }

    /**
     * Validate an optional assignment expiration before any request is sent.
     *
     * <p>A date-only value ends at 23:59 UTC. A date-time without an offset is interpreted as UTC;
     * an explicit offset is honored.</p>
     *
     * @param value ISO-8601 date or date-time, or {@code null} for no expiration
     * @return the validated value unchanged, or {@code null}
     * @throws ValidationException if the value is malformed or less than one hour ahead
     */
    public static String requireExpiration(String value) {
        if (value == null) return null;
        if (parseExpiration(value).isBefore(Instant.now().plusSeconds(3600))) {
            throw new ValidationException("Expiration must be at least one hour in the future");
        }
        return value;
    }

    static Instant parseExpiration(String value) {
        try {
            return OffsetDateTime.parse(value).toInstant();
        } catch (DateTimeParseException offsetFailure) {
            try {
                return LocalDateTime.parse(value).toInstant(ZoneOffset.UTC);
            } catch (DateTimeParseException dateTimeFailure) {
                try {
                    return LocalDate.parse(value).atTime(23, 59).toInstant(ZoneOffset.UTC);
                } catch (DateTimeParseException dateFailure) {
                    throw new ValidationException("Expiration must be an ISO-8601 date or date-time");
                }
            }
        }
    }

    /** Media type from the leading bytes, or null when the image is not PNG, JPEG or WebP. */
    static String imageContentType(byte[] data) {
        String head = new String(data, 0, Math.min(data.length, 12), StandardCharsets.ISO_8859_1);
        if (head.startsWith("\u0089PNG")) return "image/png";
        if (head.startsWith("\u00ff\u00d8\u00ff")) return "image/jpeg";
        return head.startsWith("RIFF") && head.startsWith("WEBP", 8) ? "image/webp" : null;
    }

    static void requireUniqueIds(Object value, String label, boolean allowEmpty) {
        if (!(value instanceof List<?> ids) || (!allowEmpty && ids.isEmpty())) {
            throw new ValidationException(label + " must be a list of IDs");
        }
        Set<String> unique = new HashSet<>();
        for (Object id : ids) {
            if (!(id instanceof String text) || text.isBlank() || !unique.add(text)) {
                throw new ValidationException(label + " must contain unique nonblank IDs");
            }
        }
    }

    static Map<String, Object> transferPayload(List<String> documentIds, String reason) {
        requireUniqueIds(documentIds, "Document IDs", false);
        Map<String, Object> body = new HashMap<>();
        body.put("document_ids", documentIds);
        body.put("reason", requireText(reason, "Transfer reason", 255));
        return body;
    }

    /**
     * Checks the review step before uploading or submitting an assignment.
     * @param approvers optional workspace reviewers
     * @return normalized IDs for checking that no reviewer also signs
     * @throws ValidationException for missing or duplicate IDs or unsupported verification
     */
    public static Set<String> validateApprovers(List<ApproverReference> approvers) {
        if (approvers == null || approvers.isEmpty()) return Set.of();
        Set<String> ids = new HashSet<>();
        for (var reviewer : approvers) {
            if (reviewer == null) throw new ValidationException("Approver is required");
            String id = requireId(reviewer.id(), "Approver ID");
            if (!ids.add(id.strip().toLowerCase(Locale.ROOT))) {
                throw new ValidationException("Approvers must be distinct");
            }
            String method = reviewer.verificationMethod();
            if (method != null && !"Email".equals(method) && !"Whatsapp".equals(method)) {
                throw new ValidationException("Approver verification must be Email or Whatsapp");
            }
        }
        return ids;
    }

    /**
     * Checks the existing signer IDs that will receive a copy of the signed document.
     * @param ids optional copy recipient IDs
     * @throws ValidationException if an ID is missing
     */
    public static void validateCopyReceivers(List<String> ids) {
        if (ids != null) ids.forEach(id -> requireId(id, "Copy receiver ID"));
    }

    /**
     * Require one of the {@link DocumentArtifactName} wire values.
     *
     * @param value artifact name to validate
     * @return the validated artifact name
     * @throws ValidationException if the name is null or not a documented artifact
     */
    static String requireArtifactName(String value) {
        if (value == null || Arrays.stream(DocumentArtifactName.values()).noneMatch(v -> v.getValue().equals(value))) {
            throw new ValidationException("Invalid document artifact");
        }
        return value;
    }

    /**
     * Require an activity-list {@code sort} of {@code id} or {@code -id} when one is present.
     *
     * @param query activity-list query parameters
     * @throws ValidationException if the sort is any other value
     */
    static void requireActivitySort(Map<String, Object> query) {
        Object sort = query.get("sort");
        if (sort != null && !"id".equals(sort) && !"-id".equals(sort)) {
            throw new ValidationException("Activity sort must be id or -id");
        }
    }

    /**
     * Validate and percent-encode one dynamic URL path segment without allowing dot traversal.
     *
     * @param value path segment value
     * @param name field name used in validation errors
     * @return the encoded path segment
     * @throws ValidationException if the value is blank or a dot-traversal segment
     */
    protected String pathSegment(String value, String name) {
        String segment = requireId(value, name);
        if (segment.equals(".") || segment.equals("..")) {
            throw new ValidationException(name + " is invalid");
        }
        byte[] bytes = segment.getBytes(StandardCharsets.UTF_8);
        StringBuilder encoded = new StringBuilder(bytes.length);
        for (byte item : bytes) {
            int b = item & 0xff;
            if ((b >= 'a' && b <= 'z') || (b >= 'A' && b <= 'Z') || (b >= '0' && b <= '9')
                    || b == '-' || b == '_' || b == '~') {
                encoded.append((char) b);
            } else {
                encoded.append('%').append(HEX[b >>> 4]).append(HEX[b & 0x0f]);
            }
        }
        return encoded.toString();
    }

    /**
     * Run {@code op} and translate any failure into the SDK exception hierarchy: existing
     * {@link AssinafyException}s pass through unchanged; anything else is mapped by
     * {@link ResponseHandler#toSdkException}. All the {@code call*} wrappers share this policy.
     */
    private <R> R execute(String label, ThrowingSupplier<R> op) {
        try {
            return op.get();
        } catch (AssinafyException e) {
            throw e;
        } catch (Exception e) {
            throw ResponseHandler.toSdkException(e, label);
        }
    }

    /**
     * Execute and decode a typed API request.
     *
     * @param <T> decoded response type
     * @param label operation label for wrapped failures
     * @param request HTTP operation
     * @param type target response class
     * @return decoded response data
     * @throws AssinafyException if the request fails or cannot be decoded
     */
    protected <T> T call(String label, ThrowingSupplier<HttpRawResponse> request, Class<T> type) {
        return execute(label, () -> ResponseHandler.handle(request.get(), type));
    }

    /**
     * Execute a typed request whose HTTP 404 response represents absence.
     *
     * @param <T> decoded response type
     * @param label operation label for wrapped failures
     * @param request HTTP operation
     * @param type target response class
     * @return decoded response data, or {@code null} for HTTP 404
     * @throws AssinafyException if the request otherwise fails or cannot be decoded
     */
    protected <T> T callOptional(String label, ThrowingSupplier<HttpRawResponse> request, Class<T> type) {
        try {
            return call(label, request, type);
        } catch (ApiException e) {
            if (e.getStatusCode() == 404) return null;
            throw e;
        }
    }

    /**
     * Execute and validate an API request that has no return value.
     *
     * @param label operation label for wrapped failures
     * @param request HTTP operation
     * @throws AssinafyException if the request or response validation fails
     */
    protected void callVoid(String label, ThrowingSupplier<HttpRawResponse> request) {
        execute(label, () -> {
            ResponseHandler.handleVoid(request.get());
            return null;
        });
    }

    /**
     * Execute a binary download.
     *
     * @param label operation label for wrapped failures
     * @param request binary HTTP operation
     * @return downloaded bytes
     * @throws AssinafyException if the request fails
     */
    protected byte[] callBinary(String label, ThrowingSupplier<byte[]> request) {
        return execute(label, request);
    }

    /**
     * Execute and decode a paginated list request.
     *
     * @param <T> list element type
     * @param label operation label for wrapped failures
     * @param request HTTP operation
     * @param elementType target element class
     * @return decoded list and pagination metadata
     * @throws AssinafyException if the request fails or cannot be decoded
     */
    protected <T> PaginatedResult<T> callList(String label, ThrowingSupplier<HttpRawResponse> request, Class<T> elementType) {
        return execute(label, () -> ResponseHandler.handleList(request.get(), elementType));
    }

    /**
     * Execute and decode a response as a map.
     *
     * @param label operation label for wrapped failures
     * @param request HTTP operation
     * @return decoded response map
     * @throws AssinafyException if the request fails or cannot be decoded
     */
    protected Map<String, Object> callMap(String label, ThrowingSupplier<HttpRawResponse> request) {
        return execute(label, () -> ResponseHandler.handleMap(request.get()));
    }

    /**
     * Log diagnostic detail without allowing a logger failure to affect an API operation.
     *
     * @param message event message
     * @param context structured event fields
     */
    protected void logDebug(String message, Map<String, Object> context) {
        try {
            logger.debug(message, context);
        } catch (RuntimeException ignored) {
            // Logging is diagnostic only.
        }
    }

    /**
     * Log operational information without allowing a logger failure to affect an API operation.
     *
     * @param message event message
     * @param context structured event fields
     */
    protected void logInfo(String message, Map<String, Object> context) {
        try {
            logger.info(message, context);
        } catch (RuntimeException ignored) {
            // Logging is diagnostic only.
        }
    }

    /**
     * Log a warning without allowing a logger failure to affect an API operation.
     *
     * @param message event message
     * @param context structured event fields
     */
    protected void logWarn(String message, Map<String, Object> context) {
        try {
            logger.warn(message, context);
        } catch (RuntimeException ignored) {
            // Logging is diagnostic only.
        }
    }

    /**
     * Serialize a request value to JSON.
     *
     * @param obj request value
     * @return serialized JSON
     * @throws AssinafyException if serialization fails
     */
    protected String serialise(Object obj) {
        try {
            return ResponseHandler.serialize(obj);
        } catch (Exception e) {
            throw new AssinafyException("Failed to serialise request: " + e.getMessage(), Map.of(), e);
        }
    }

    /**
     * Convert a request DTO into a mutable wire map using the DTO's own Jackson annotations
     * ({@code @JsonProperty} names and {@code @JsonInclude(NON_NULL)}), so callers can apply a
     * small post-transform without restating the field names. Returns an empty map for {@code null}.
     *
     * @param dto request DTO, or {@code null}
     * @return a mutable wire-field map
     */
    protected Map<String, Object> toMap(Object dto) {
        if (dto == null) return new HashMap<>();
        return ResponseHandler.convertToMap(dto);
    }

    /**
     * URL-encode a query value as UTF-8 form data.
     *
     * @param value query value; {@code null} becomes empty
     * @return encoded value
     */
    protected static String encode(String value) {
        return URLEncoder.encode(value != null ? value : "", StandardCharsets.UTF_8);
    }

    /**
     * Append a URL-encoded signer access-code query parameter.
     *
     * @param path request path, optionally with existing query parameters
     * @param signerAccessCode signer access code
     * @return the path with {@code signer-access-code} appended
     */
    protected static String withAccessCode(String path, String signerAccessCode) {
        String sep = path.indexOf('?') >= 0 ? "&" : "?";
        return path + sep + "signer-access-code=" + encode(signerAccessCode);
    }

    static String signingPath(String path, String signerAccessCode, boolean scrolledToEnd) {
        return withAccessCode(path, signerAccessCode) + (scrolledToEnd ? "&scrolled_to_end=true" : "");
    }

    /**
     * Build the query shared by account and user document-statistics endpoints.
     *
     * @param granularity {@code monthly}, {@code daily}, or {@code null} for monthly
     * @param month optional month in {@code YYYY-MM} format; required for daily data
     * @return validated query parameters
     * @throws ValidationException if granularity or month is invalid
     */
    protected static Map<String, Object> statsQuery(String granularity, String month) {
        String value = granularity != null ? granularity : "monthly";
        if (!value.equals("monthly") && !value.equals("daily")) {
            throw new ValidationException("Granularity must be monthly or daily");
        }
        if (value.equals("daily") && (month == null || month.isBlank())) {
            throw new ValidationException("Daily statistics require a month in YYYY-MM format");
        }
        if (month != null) {
            try {
                if (!month.matches("\\d{4}-\\d{2}")) throw new DateTimeParseException("", month, 0);
                YearMonth.parse(month);
            } catch (DateTimeParseException e) {
                throw new ValidationException("Month must be in YYYY-MM format");
            }
        }
        Map<String, Object> query = new HashMap<>();
        query.put("granularity", value);
        if (month != null) query.put("month", month);
        return query;
    }
}
