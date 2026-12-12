package com.assinafy.sdk.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;

/** The workspace's plan and what is left of it. */
@JsonIgnoreProperties(ignoreUnknown = true)
public class AccountUsage {

    /** Creates an empty response. */
    public AccountUsage() {}

    /**
     * A subscription feature.
     * @param id feature ID
     * @param code stable feature code
     * @param name display name
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Feature(String id, String code, String name) {}

    @JsonProperty("type")
    private String type;

    @JsonProperty("features")
    private List<Feature> features;

    /** {@return plan or custom_contract, or null when absent} */
    public String getType() { return type; }

    /**
     * Sets the subscription type.
     * @param type subscription type
     */
    public void setType(String type) { this.type = type; }

    /** {@return subscription features, or null when absent} */
    public List<Feature> getFeatures() { return features; }

    /**
     * Sets the subscription features.
     * @param features available features
     */
    public void setFeatures(List<Feature> features) { this.features = features; }

    @JsonProperty("plan")
    private String plan;

    /** The plan's name. <code>null</code> when the subscription has no plan or its plan was retired.
     * @return the plan value, or null when absent
     */
    public String getPlan() { return plan; }

    /** Sets plan.
     * @param value the plan value
     */
    public void setPlan(String value) { plan = value; }

    @JsonProperty("documents_renewal_date")
    private String documentsRenewalDate;

    /** When the document allowance next renews. On a custom contract, the next boundary of the contract's billing day. <code>null</code> while the subscription awaits its first payment, or on a contract with no billing day.
     * @return the documents_renewal_date value, or null when absent
     */
    public String getDocumentsRenewalDate() { return documentsRenewalDate; }

    /** Sets documents_renewal_date.
     * @param value the documents_renewal_date value
     */
    public void setDocumentsRenewalDate(String value) { documentsRenewalDate = value; }

    @JsonProperty("balances")
    private Map<String, Balance> balances;

    /** Document and credit balances, as in **Get current subscription**.
     * @return the balances value, or null when absent
     */
    public Map<String, Balance> getBalances() { return balances; }

    /** Sets balances.
     * @param value the balances value
     */
    public void setBalances(Map<String, Balance> value) { balances = value; }

}
