package com.assinafy.sdk.resources;

import com.assinafy.sdk.exceptions.ValidationException;
import com.assinafy.sdk.models.enums.AssignmentMethod;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.math.BigDecimal;

/**
 * Signer rules shared by assignments, envelopes, scheduled sends and template documents: the
 * delivery-method vocabulary, embedded signing, credit ceilings, idempotency keys, collect
 * entries and signer capacities. Signing order applies to assignments only.
 */
final class SigningRules {

    /**
     * Accepted {@code verification_method} values. {@code Bypass} (signing without a verification
     * code) is gated by the workspace's {@code VerificationBypass} signing feature.
     */
    static final Set<String> VERIFICATION_METHODS = Set.of(
            "Email", "Whatsapp", "DigitalCertificate", "IdDocumentFaceMatchBasic", "Bypass");

    /**
     * Documented {@code notification_methods} values. A {@code Bypass} signer may also name
     * {@code Bypass} itself, the value the API echoes for a signer sent no invitation.
     */
    static final Set<String> NOTIFICATION_METHODS = Set.of("Email", "Whatsapp");

    private static final String BYPASS = "Bypass";

    /** Documented {@code method} values, taken from the public enum so the two cannot drift. */
    static final Set<String> ASSIGNMENT_METHODS = Arrays.stream(AssignmentMethod.values())
            .map(AssignmentMethod::getValue)
            .collect(Collectors.toUnmodifiableSet());

    private static final String DIGITAL_CERTIFICATE = "DigitalCertificate";

    /** Stable validation code for a certificate signer without a known virtual method. */
    static final String DIGITAL_CERTIFICATE_REQUIRES_VIRTUAL_METHOD =
            "digital_certificate_requires_virtual_method";

    static final Set<String> SIGNER_CAPACITIES = Set.of(
            "Sign", "Approve", "Acknowledge", "Party", "Witness", "Intervening", "Receipt",
            "IssuerEndorserGuarantor", "IssuerEndorserGuarantorSurety", "Surety", "PartySurety",
            "JointDebtor", "PartyJointDebtor", "ContractingParty", "ContractedParty", "Landlord",
            "Tenant", "Buyer", "Seller", "AttorneyInFact", "LegalRepresentative", "Employer", "Employee");

    private SigningRules() {}

    static void validateCreditCeiling(BigDecimal value) {
        if (value != null && value.signum() < 0) {
            throw new ValidationException("Credit ceiling must be nonnegative");
        }
    }

    static void validateReminder(String value) {
        if (value != null && !"daily".equals(value) && !"weekly".equals(value)) {
            throw new ValidationException("Reminder must be daily or weekly");
        }
    }

    static void validateEmbedded(Boolean embedded, String verificationMethod) {
        if (Boolean.TRUE.equals(embedded) && verificationMethod != null
                && !Set.of("Email", "Whatsapp", "Bypass").contains(verificationMethod)) {
            throw new ValidationException("Embedded signers require Email, Whatsapp or Bypass verification");
        }
    }

    static void validateIdempotencyKey(String value) {
        if (value != null && (value.isBlank() || value.chars().anyMatch(c -> c < 32 || c > 126))) {
            throw new ValidationException("Idempotency key must be nonblank printable ASCII");
        }
    }

    static int validateEntries(List<Object> entries, Set<String> signerIds, boolean inferSigners) {
        if (entries == null || entries.isEmpty()) throw new ValidationException("Collect assignments require entries");
        Set<String> placed = new HashSet<>();
        int count = 0;
        for (Object entry : entries) {
            if (!(entry instanceof Map<?, ?> page) || !(page.get("page_id") instanceof String pageId)
                    || pageId.isBlank() || !(page.get("fields") instanceof List<?> fields)) {
                throw new ValidationException("Each entry requires page_id and a fields list");
            }
            for (Object item : fields) {
                if (!(item instanceof Map<?, ?> field) || !(field.get("signer_id") instanceof String signerId)
                        || signerId.isBlank() || !(field.get("field_id") instanceof String fieldId) || fieldId.isBlank()
                        || !(field.get("display_settings") instanceof Map<?, ?> geometry)) {
                    throw new ValidationException("Each field requires signer_id, field_id and display_settings");
                }
                for (String key : List.of("left", "top", "width", "height", "fontSize")) {
                    if (!(geometry.get(key) instanceof Number number) || !Double.isFinite(number.doubleValue())
                            || number.doubleValue() < 0
                            || (number.doubleValue() == 0 && !key.equals("left") && !key.equals("top"))) {
                        throw new ValidationException("Invalid field geometry: " + key);
                    }
                }
                placed.add(signerId);
                count++;
            }
        }
        if (placed.isEmpty()) throw new ValidationException("Collect assignments require a placed field");
        if (!placed.containsAll(signerIds) || (!inferSigners && !signerIds.containsAll(placed))) {
            throw new ValidationException("Field signers must match the document signers");
        }
        return count;
    }

    /**
     * One signer's ordering inputs, decoupled from the request DTO that supplied them.
     *
     * @param step requested signing step, or {@code null} when the caller sends no order
     * @param verificationMethod requested verification method, or {@code null}
     */
    record Placement(Integer step, String verificationMethod) {}

    /**
     * Validate an assignment {@code method} value.
     *
     * @param method requested method, or {@code null} to accept the server/SDK default
     * @throws ValidationException if the method is not a documented value
     */
    static void validateMethod(String method) {
        if (method != null && !ASSIGNMENT_METHODS.contains(method)) {
            throw new ValidationException("Assignment method must be virtual or collect");
        }
    }

    /**
     * Validate one signer's delivery-method selection.
     *
     * @param verificationMethod requested verification method, or {@code null}
     * @param notificationMethods requested notification methods, or {@code null}
     * @throws ValidationException if a value is unsupported, more than one notification is
     *         selected, or verification and notification are incompatible
     */
    static void validateDeliveryMethods(String verificationMethod, List<String> notificationMethods) {
        if (verificationMethod != null && !VERIFICATION_METHODS.contains(verificationMethod)) {
            throw new ValidationException(
                    "Verification method must be Email, Whatsapp, DigitalCertificate, IdDocumentFaceMatchBasic or Bypass");
        }
        boolean bypass = BYPASS.equals(verificationMethod);
        if (notificationMethods != null && notificationMethods.stream().anyMatch(method -> method == null
                || !NOTIFICATION_METHODS.contains(method) && !(bypass && BYPASS.equals(method)))) {
            throw new ValidationException(bypass
                    ? "Notification methods must contain Email, Whatsapp or Bypass"
                    : "Notification methods must contain Email or Whatsapp");
        }
        if (notificationMethods != null && notificationMethods.size() > 1) {
            throw new ValidationException("A signer may use only one notification method");
        }
        if (("Email".equals(verificationMethod) || "Whatsapp".equals(verificationMethod))
                && notificationMethods != null && !notificationMethods.isEmpty()
                && !verificationMethod.equals(notificationMethods.getFirst())) {
            throw new ValidationException("Verification and notification methods must match");
        }
    }

    /**
     * Validate an assignment's signing order: either every signer supplies a step or none does,
     * the supplied steps are contiguous from 1, and a digital-certificate signer is alone in its
     * step.
     *
     * @param placements one entry per signer, in request order
     * @throws ValidationException if the signing order is invalid
     */
    static void validateSigningOrder(List<Placement> placements) {
        boolean anyStep = false;
        boolean missingStep = false;
        Set<Integer> steps = new HashSet<>();
        Map<Integer, Integer> signersPerStep = new HashMap<>();
        for (Placement placement : placements) {
            Integer step = placement.step();
            anyStep |= step != null;
            missingStep |= step == null;
            signersPerStep.merge(step != null ? step : 1, 1, Integer::sum);
            if (step != null) steps.add(step);
        }
        if (anyStep && missingStep) {
            throw new ValidationException("Every signer must provide a step when signing order is used");
        }
        for (int step = 1; step <= steps.size(); step++) {
            if (!steps.contains(step)) {
                throw new ValidationException("Signer steps must be contiguous starting at 1");
            }
        }
        for (Placement placement : placements) {
            if (DIGITAL_CERTIFICATE.equals(placement.verificationMethod())
                    && signersPerStep.get(placement.step() != null ? placement.step() : 1) > 1) {
                throw new ValidationException("A DigitalCertificate signer must be alone in its step");
            }
        }
    }

    /**
     * Reject a certificate signer unless the assignment is known to be virtual.
     *
     * @param method effective assignment method, or {@code null} when the API derives it
     * @param placements one entry per signer
     * @throws ValidationException if a certificate signer could receive an unusable assignment
     */
    static void validateDigitalCertificateMethod(String method, List<Placement> placements) {
        if (AssignmentMethod.VIRTUAL.getValue().equals(method)
                || placements.stream().noneMatch(
                        placement -> DIGITAL_CERTIFICATE.equals(placement.verificationMethod()))) {
            return;
        }
        Map<String, Object> errors = new HashMap<>();
        errors.put("code", DIGITAL_CERTIFICATE_REQUIRES_VIRTUAL_METHOD);
        errors.put("method", method);
        throw new ValidationException(
                "DigitalCertificate signers require method: virtual", errors);
    }
}
