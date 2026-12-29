package com.assinafy.sdk.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Origin metadata (IP address and user agent) captured for a document activity.
 * {@code null} when the originating request context is not recorded.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class ActivityOrigin {

    @JsonProperty("ip")
    private String ip;

    @JsonProperty("location")
    private Location location;

    /** {@return the approximate location of the address, or null when unknown} */
    public Location getLocation() { return location; }

    /**
     * Sets {@code location}.
     * @param value the approximate location of the address, or null when unknown
     */
    public void setLocation(Location value) { location = value; }

    @JsonProperty("user-agent")
    private String userAgent;

    /**
     * Creates an empty activity origin.
     */
    public ActivityOrigin() {}

    /**
     * Returns the IP address.
     *
     * @return the IP address
     */
    public String getIp() { return ip; }

    /**
     * Sets the IP address.
     *
     * @param ip the IP address
     */
    public void setIp(String ip) { this.ip = ip; }

    /**
     * Returns the user agent.
     *
     * @return the user agent
     */
    public String getUserAgent() { return userAgent; }

    /**
     * Sets the user agent.
     *
     * @param userAgent the user agent
     */
    public void setUserAgent(String userAgent) { this.userAgent = userAgent; }

    /**
     * Approximate location of an IP address. Any value may be null.
     *
     * @param city city name
     * @param region region name
     * @param regionCode region code, such as SC
     * @param postalCode postal code
     * @param country two-letter country code
     * @param continent two-letter continent code
     * @param latitude latitude as text
     * @param longitude longitude as text
     * @param timezone time zone name, such as America/Sao_Paulo
     * @param metroCode metro area code
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Location(
            @JsonProperty("city") String city,
            @JsonProperty("region") String region,
            @JsonProperty("region_code") String regionCode,
            @JsonProperty("postal_code") String postalCode,
            @JsonProperty("country") String country,
            @JsonProperty("continent") String continent,
            @JsonProperty("latitude") String latitude,
            @JsonProperty("longitude") String longitude,
            @JsonProperty("timezone") String timezone,
            @JsonProperty("metro_code") String metroCode) {}
}
