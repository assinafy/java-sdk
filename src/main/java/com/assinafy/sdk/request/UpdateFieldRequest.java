package com.assinafy.sdk.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Request payload for updating a field definition.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UpdateFieldRequest {

    @JsonProperty("name")
    private String name;

    @JsonProperty("type")
    private String type;

    @JsonProperty("choices")
    private List<String> choices;

    @JsonProperty("display")
    private String display;

    private boolean displaySet;

    @JsonProperty("regex")
    private String regex;

    @JsonProperty("is_required")
    private Boolean isRequired;

    @JsonProperty("is_active")
    private Boolean isActive;

    /**
     * Creates an empty field-definition update request.
     */
    public UpdateFieldRequest() {}

    /**
     * Creates a builder for a field-definition update request.
     *
     * @return a new builder
     */
    public static Builder builder() { return new Builder(); }

    /**
     * Returns the name.
     *
     * @return the name
     */
    public String getName() { return name; }

    /**
     * Sets the name.
     *
     * @param name the name
     */
    public void setName(String name) { this.name = name; }

    /**
     * Returns the type.
     *
     * @return the type
     */
    public String getType() { return type; }

    /**
     * Sets the type.
     *
     * @param type the type
     */
    public void setType(String type) { this.type = type; }

    /**
     * Returns the regex.
     *
     * @return the regex
     */
    public String getRegex() { return regex; }

    /**
     * Sets the regex.
     *
     * @param regex delimited pattern of up to 255 characters, such as {@code /^[A-Z]+$/}; checked on
     *              text, personName and companyName values
     */
    public void setRegex(String regex) { this.regex = regex; }

    /**
     * Returns the required flag.
     *
     * @return the required flag
     */
    public Boolean getIsRequired() { return isRequired; }

    /**
     * Sets the required flag.
     *
     * @param isRequired the required flag
     */
    public void setIsRequired(Boolean isRequired) { this.isRequired = isRequired; }

    /**
     * Returns the active flag.
     *
     * @return the active flag
     */
    public Boolean getIsActive() { return isActive; }

    /**
     * Sets the active flag.
     *
     * @param isActive the active flag
     */
    public void setIsActive(Boolean isActive) { this.isActive = isActive; }

    /** {@return 2–20 distinct plain-text labels for a choice field, or null when absent} */
    public List<String> getChoices() { return choices; }

    /**
     * Sets choices.
     * @param choices 2–20 distinct plain-text labels for a choice field, or null when absent
     */
    public void setChoices(List<String> choices) { this.choices = choices; }

    /** {@return whether the update specifies a display, including an explicit null} */
    public boolean hasDisplay() { return displaySet; }

    /** {@return menu or radio for a choice field, or explicit null to restore the menu} */
    public String getDisplay() { return display; }

    /**
     * Sets display.
     * @param display menu or radio for a choice field, or explicit null to restore the menu
     */
    public void setDisplay(String display) { this.display = display; displaySet = true; }

    /**
     * Builder for {@link UpdateFieldRequest}.
     */
    public static final class Builder {
        private final UpdateFieldRequest req = new UpdateFieldRequest();

        /** Creates an empty builder. */
        public Builder() {}

        /**
         * Sets the name for the object being built.
         *
         * @param name the name
         * @return this builder
         */
        public Builder name(String name) { req.setName(name); return this; }

        /**
         * Sets the type for the object being built.
         *
         * @param type the type
         * @return this builder
         */
        public Builder type(String type) { req.setType(type); return this; }

        /**
         * Sets the regex for the object being built.
         *
         * @param regex delimited pattern of up to 255 characters, such as {@code /^[A-Z]+$/}; checked on
     *              text, personName and companyName values
         * @return this builder
         */
        public Builder regex(String regex) { req.setRegex(regex); return this; }

        /**
         * Sets the required flag for the object being built.
         *
         * @param v whether the field is required
         * @return this builder
         */
        public Builder isRequired(boolean v) { req.setIsRequired(v); return this; }

        /**
         * Sets the active flag for the object being built.
         *
         * @param v whether the field is active
         * @return this builder
         */
        public Builder isActive(boolean v) { req.setIsActive(v); return this; }

        /**
         * Sets the field's choices.
         * @param choices 2–20 distinct plain-text labels for a choice field, or null when absent
         * @return this builder
         */
        public Builder choices(List<String> choices) { req.setChoices(choices); return this; }

        /**
         * Sets the field's display.
         * @param display menu or radio for a choice field, or explicit null to restore the menu
         * @return this builder
         */
        public Builder display(String display) { req.setDisplay(display); return this; }

        /**
         * Builds the configured field-definition update request.
         *
         * @return the configured field-definition update request
         */
        public UpdateFieldRequest build() { return req; }
    }
}
