package com.assinafy.sdk.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Represents the webhook dispatch in an Assinafy API response.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class WebhookDispatch {

    /** Resource type discriminator; always {@code activity_dispatching_history} when present. */
    @JsonProperty("resource")
    private String resource;

    @JsonProperty("id")
    private String id;

    @JsonProperty("event")
    private String event;

    @JsonProperty("activity_id")
    private Long activityId;

    @JsonProperty("endpoint")
    private String endpoint;

    @JsonProperty("endpoint_id")
    private String endpointId;

    @JsonProperty("webhook_id")
    private String webhookId;

    @JsonProperty("kind")
    private String kind;

    @JsonProperty("attempt")
    private Integer attempt;

    @JsonProperty("will_retry")
    private Boolean willRetry;

    @JsonProperty("payload")
    private Object payload;

    @JsonProperty("delivered")
    private Boolean delivered;

    @JsonProperty("http_status")
    private Integer httpStatus;

    @JsonProperty("response_body")
    private String responseBody;

    @JsonProperty("error")
    private String error;

    @JsonProperty("created_at")
    private String createdAt;

    @JsonProperty("updated_at")
    private String updatedAt;

    /**
     * Creates an empty webhook dispatch.
     */
    public WebhookDispatch() {}

    /**
     * Returns the ID of the webhook endpoint the delivery was sent to.
     *
     * @return the endpoint ID, or {@code null} once that endpoint is deleted
     */
    public String getEndpointId() { return endpointId; }

    /**
     * Sets the endpoint ID.
     *
     * @param endpointId the endpoint ID
     */
    public void setEndpointId(String endpointId) { this.endpointId = endpointId; }

    /**
     * Returns the Standard Webhooks delivery ID used for receiver deduplication.
     *
     * @return the webhook ID, or {@code null}
     */
    public String getWebhookId() { return webhookId; }

    /**
     * Sets the Standard Webhooks delivery ID.
     *
     * @param webhookId the webhook ID
     */
    public void setWebhookId(String webhookId) { this.webhookId = webhookId; }

    /**
     * Returns {@code scheduled}, {@code probe}, or {@code manual}.
     *
     * @return the dispatch kind
     */
    public String getKind() { return kind; }

    /**
     * Sets the dispatch kind.
     *
     * @param kind dispatch kind
     */
    public void setKind(String kind) { this.kind = kind; }

    /**
     * Returns the delivery attempt number.
     *
     * @return the attempt number, or {@code null}
     */
    public Integer getAttempt() { return attempt; }

    /**
     * Sets the delivery attempt number.
     *
     * @param attempt attempt number, or {@code null}
     */
    public void setAttempt(Integer attempt) { this.attempt = attempt; }

    /**
     * Returns whether the server has another retry scheduled.
     *
     * @return the retry flag
     */
    public Boolean getWillRetry() { return willRetry; }

    /**
     * Sets whether another retry is scheduled.
     *
     * @param willRetry retry flag
     */
    public void setWillRetry(Boolean willRetry) { this.willRetry = willRetry; }

    /**
     * Returns the resource type.
     *
     * @return the resource type
     */
    public String getResource() { return resource; }

    /**
     * Sets the resource type.
     *
     * @param resource the resource type
     */
    public void setResource(String resource) { this.resource = resource; }

    /**
     * Returns the ID.
     *
     * @return the ID
     */
    public String getId() { return id; }

    /**
     * Sets the ID.
     *
     * @param id the ID
     */
    public void setId(String id) { this.id = id; }

    /**
     * Returns the event type, null when its activity no longer exists.
     *
     * @return the event
     */
    public String getEvent() { return event; }

    /**
     * Sets the event.
     *
     * @param event the event
     */
    public void setEvent(String event) { this.event = event; }

    /**
     * Returns the activity id.
     *
     * @return the activity id
     */
    public Long getActivityId() { return activityId; }

    /**
     * Sets the activity id.
     *
     * @param activityId the activity id
     */
    public void setActivityId(Long activityId) { this.activityId = activityId; }

    /**
     * Returns the endpoint.
     *
     * @return the endpoint
     */
    public String getEndpoint() { return endpoint; }

    /**
     * Sets the endpoint.
     *
     * @param endpoint the endpoint
     */
    public void setEndpoint(String endpoint) { this.endpoint = endpoint; }

    /**
     * Returns the payload.
     *
     * @return the payload
     */
    public Object getPayload() { return payload; }

    /**
     * Sets the payload.
     *
     * @param payload the payload
     */
    public void setPayload(Object payload) { this.payload = payload; }

    /**
     * Returns the delivery flag.
     *
     * @return the delivery flag
     */
    public Boolean getDelivered() { return delivered; }

    /**
     * Sets the delivery flag.
     *
     * @param delivered the delivery flag
     */
    public void setDelivered(Boolean delivered) { this.delivered = delivered; }

    /**
     * Returns the http status.
     *
     * @return the http status
     */
    public Integer getHttpStatus() { return httpStatus; }

    /**
     * Sets the http status.
     *
     * @param httpStatus the http status
     */
    public void setHttpStatus(Integer httpStatus) { this.httpStatus = httpStatus; }

    /**
     * Returns the endpoint response body. The API cuts it at 2,000 bytes and returns it to
     * workspace owners only.
     *
     * @return the response body
     */
    public String getResponseBody() { return responseBody; }

    /**
     * Sets the response body.
     *
     * @param responseBody the response body
     */
    public void setResponseBody(String responseBody) { this.responseBody = responseBody; }

    /**
     * Returns the error.
     *
     * @return the error
     */
    public String getError() { return error; }

    /**
     * Sets the error.
     *
     * @param error the error
     */
    public void setError(String error) { this.error = error; }

    /**
     * Returns the creation timestamp.
     *
     * @return the creation timestamp
     */
    public String getCreatedAt() { return createdAt; }

    /**
     * Sets the creation timestamp.
     *
     * @param createdAt the creation timestamp
     */
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    /**
     * Returns the last-update timestamp.
     *
     * @return the last-update timestamp
     */
    public String getUpdatedAt() { return updatedAt; }

    /**
     * Sets the last-update timestamp.
     *
     * @param updatedAt the last-update timestamp
     */
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
    @JsonProperty("duration_ms")
    private Long durationMs;

    /** How long the endpoint took to answer or fail, in milliseconds. <code>null</code> when no request was sent (a host that does not resolve, an address that is not public) and on entries recorded before it was measured.
     * @return the duration_ms value, or null when absent
     */
    public Long getDurationMs() { return durationMs; }

    /** Sets duration_ms.
     * @param value the duration_ms value
     */
    public void setDurationMs(Long value) { durationMs = value; }

}
