package com.assinafy.sdk.exceptions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalInt;

/**
 * Indicates an HTTP or response-envelope error returned by the Assinafy API.
 *
 * <p>Response collections and headers are exposed as immutable snapshots. Header lookup is
 * case-insensitive.
 *
 * <p>The API rate-limits requests per minute and reports the quota on every limited response with
 * {@code X-Rate-Limit-Limit}, {@code X-Rate-Limit-Remaining} and {@code X-Rate-Limit-Reset}; a
 * {@code 429 Too Many Requests} also carries {@code Retry-After}. {@link #getRateLimitLimit()},
 * {@link #getRateLimitRemaining()}, {@link #getRateLimitReset()} and {@link #getRetryAfter()}
 * return those values.
 *
 * <p>Refusals a client can act on carry a {@code code} ({@link #getCode()}), such as
 * {@code PlanRestricted}, {@code FreePlanSignerLimit}, {@code InsufficientScope},
 * {@code DocumentNotReady}, {@code DocumentClosed}, {@code EnvelopeOpen}, {@code TermsNotAccepted}
 * or {@code SignerDataUnconfirmed}. A {@code 400} about specific fields lists one
 * {@link FieldError} per field ({@link #getFieldErrors()}):
 *
 * <pre>{@code
 * {
 *   "status": 400,
 *   "message": "Full Name cannot be blank.",
 *   "data": null,
 *   "errors": [{ "field": "full_name", "code": "Required", "message": "Full Name cannot be blank." }]
 * }
 * }</pre>
 */
public class ApiException extends AssinafyException {

    /**
     * One field the API refused.
     *
     * @param field the field as sent, dotted when nested ({@code address.line1}); {@code null} when
     *              the request as a whole is refused
     * @param code {@code Required}, {@code UnknownField} or {@code Invalid}; contract endpoints use
     *             codes of their own
     * @param message human-readable message in the platform's language
     */
    public record FieldError(String field, String code, String message) {}

    private static final long serialVersionUID = 1L;

    /** API status code. */
    private final int statusCode;
    /** Decoded response data. */
    @SuppressWarnings("serial") // Decoded API data may contain caller-defined value types.
    private final Object responseData;
    /** Normalized response headers. */
    @SuppressWarnings("serial") // This immutable view is diagnostic state, not a wire format.
    private final Map<String, String> responseHeaders;

    /**
     * Create an API exception without response headers or an underlying cause.
     *
     * @param message error message
     * @param statusCode HTTP or response-envelope status code
     * @param responseData decoded response body or envelope
     */
    public ApiException(String message, int statusCode, Object responseData) {
        this(message, statusCode, responseData, Map.of(), null);
    }

    /**
     * Create an API exception with an underlying cause.
     *
     * @param message error message
     * @param statusCode HTTP or response-envelope status code
     * @param responseData decoded response body or envelope
     * @param cause underlying failure
     */
    public ApiException(String message, int statusCode, Object responseData, Throwable cause) {
        this(message, statusCode, responseData, Map.of(), cause);
    }

    /**
     * Create an API exception with response headers.
     *
     * @param message error message
     * @param statusCode HTTP or response-envelope status code
     * @param responseData decoded response body or envelope
     * @param headers response headers; names are normalized for case-insensitive lookup
     */
    public ApiException(String message, int statusCode, Object responseData, Map<String, String> headers) {
        this(message, statusCode, responseData, headers, null);
    }

    /**
     * Create an API exception with response headers and an underlying cause.
     *
     * @param message error message
     * @param statusCode HTTP or response-envelope status code
     * @param responseData decoded response body or envelope
     * @param headers response headers; names are normalized for case-insensitive lookup
     * @param cause underlying failure
     */
    public ApiException(String message, int statusCode, Object responseData,
                        Map<String, String> headers, Throwable cause) {
        super(message, Map.of("statusCode", statusCode), cause);
        this.statusCode = statusCode;
        this.responseData = snapshot(responseData);
        Map<String, String> copy = new LinkedHashMap<>();
        if (headers != null) {
            headers.forEach((name, value) -> copy.put(name.toLowerCase(Locale.ROOT), value));
        }
        this.responseHeaders = Collections.unmodifiableMap(copy);
    }

    /**
     * Build the most specific {@link ApiException} subtype for the HTTP status:
     * {@link AuthenticationException} for 401/403, {@link RateLimitException} for 429,
     * otherwise a plain {@code ApiException}. The message is the response
     * envelope's {@code message}; when that is blank, the first {@code errors} entry's message,
     * then the {@code error} field.
     *
     * @param statusCode HTTP or response-envelope status code
     * @param responseData decoded response body or envelope
     * @return the status-specific API exception
     */
    public static ApiException fromResponse(int statusCode, Object responseData) {
        return fromResponse(statusCode, responseData, Map.of());
    }

    /**
     * Build the most specific API exception and retain response headers.
     *
     * @param statusCode HTTP or response-envelope status code
     * @param responseData decoded response body or envelope
     * @param headers response headers
     * @return the status-specific API exception
     */
    public static ApiException fromResponse(int statusCode, Object responseData,
                                            Map<String, String> headers) {
        String message = extractMessage(responseData, statusCode);
        return switch (statusCode) {
            case 401, 403 -> new AuthenticationException(message, statusCode, responseData, headers);
            case 429 -> new RateLimitException(message, statusCode, responseData, headers);
            default -> new ApiException(message, statusCode, responseData, headers);
        };
    }

    private static String extractMessage(Object responseData, int statusCode) {
        if (responseData instanceof Map<?, ?> map) {
            Object msg = map.get("message");
            if (msg instanceof String s && !s.isBlank()) {
                return s;
            }
            if (map.get("errors") instanceof List<?> errors && !errors.isEmpty()
                    && errors.get(0) instanceof Map<?, ?> first
                    && first.get("message") instanceof String s && !s.isBlank()) {
                return s;
            }
            Object err = map.get("error");
            if (err instanceof String s && !s.isBlank()) {
                return s;
            }
        }
        if (responseData instanceof String s && !s.isBlank()) {
            return s;
        }
        return "API request failed with status " + statusCode;
    }

    /** {@return the HTTP or response-envelope status code} */
    public int getStatusCode() {
        return statusCode;
    }

    /** {@return an immutable shallow snapshot of decoded collection data, or the decoded scalar} */
    public Object getResponseData() {
        return responseData;
    }

    /**
     * Return the refusal code of the API's error envelope.
     *
     * @return the {@code code} member, such as {@code DocumentClosed}, or {@code null} when the body
     *         carries only a message
     */
    public String getCode() {
        return responseData instanceof Map<?, ?> map && map.get("code") instanceof String code
                && !code.isBlank() ? code : null;
    }

    /**
     * Return the per-field entries of a field-validation {@code 400}.
     *
     * @return an immutable list of the {@code errors} entries; empty when the body has none
     */
    public List<FieldError> getFieldErrors() {
        if (!(responseData instanceof Map<?, ?> map) || !(map.get("errors") instanceof List<?> entries)) {
            return List.of();
        }
        return entries.stream()
                .filter(Map.class::isInstance)
                .map(entry -> (Map<?, ?>) entry)
                .map(entry -> new FieldError(text(entry.get("field")), text(entry.get("code")),
                        text(entry.get("message"))))
                .toList();
    }

    private static String text(Object value) {
        return value instanceof String s ? s : null;
    }

    /** {@return immutable response headers with lowercase names} */
    public Map<String, String> getResponseHeaders() {
        return responseHeaders;
    }

    /**
     * Return one response header using a case-insensitive name.
     *
     * @param name header name; {@code null} returns {@code null}
     * @return the header value, or {@code null} when absent
     */
    public String getResponseHeader(String name) {
        return name != null ? responseHeaders.get(name.toLowerCase(Locale.ROOT)) : null;
    }

    /** {@return {@code X-Rate-Limit-Limit}, the requests allowed in the current window, when sent} */
    public OptionalInt getRateLimitLimit() {
        return intHeader("x-rate-limit-limit");
    }

    /** {@return {@code X-Rate-Limit-Remaining}, the requests left in the current window, when sent} */
    public OptionalInt getRateLimitRemaining() {
        return intHeader("x-rate-limit-remaining");
    }

    /** {@return {@code X-Rate-Limit-Reset}, the seconds until the window resets, when sent} */
    public OptionalInt getRateLimitReset() {
        return intHeader("x-rate-limit-reset");
    }

    /**
     * Return the {@code Retry-After} delay a {@code 429 Too Many Requests} response carries.
     *
     * @return the seconds to wait before retrying, or empty when the header is absent or is not a
     *         number of seconds
     */
    public OptionalInt getRetryAfter() {
        return intHeader("retry-after");
    }

    private OptionalInt intHeader(String name) {
        String value = responseHeaders.get(name);
        if (value == null) return OptionalInt.empty();
        try {
            return OptionalInt.of(Integer.parseInt(value.trim()));
        } catch (NumberFormatException e) {
            return OptionalInt.empty();
        }
    }

    private static Object snapshot(Object value) {
        if (value instanceof Map<?, ?> map) {
            return Collections.unmodifiableMap(new LinkedHashMap<>(map));
        }
        if (value instanceof List<?> list) {
            return Collections.unmodifiableList(new ArrayList<>(list));
        }
        return value;
    }
}
