package com.assinafy.sdk.resources;

import com.assinafy.sdk.exceptions.AssinafyException;
import com.assinafy.sdk.exceptions.ValidationException;
import com.assinafy.sdk.helper.MockApiHttpClient;
import com.assinafy.sdk.models.Assignment;
import com.assinafy.sdk.models.enums.AssignmentMethod;
import com.assinafy.sdk.request.CreateAssignmentRequest;
import com.assinafy.sdk.request.SignerReference;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

class AssignmentResourceTest {

    private static final String ASSIGNMENT_RESPONSE = "{\"status\":200,\"data\":{\"id\":\"assignment-1\"}}";

    @Test
    void sendsAssignmentKeyOnlyInTheHeaderAndPreservesConflicts() {
        var http = new MockApiHttpClient().enqueue(200, ASSIGNMENT_RESPONSE)
                .enqueue(409, """
                        {"status":409,"code":"IdempotencyKeyInUse","message":"Try again"}
                        """);
        var assignments = new AssignmentResource(http);
        var request = CreateAssignmentRequest.builder().signers(List.of(SignerReference.ofId("s")))
                .requireSignatureImage(true).build();
        for (String key : List.of("", " ", "a\nb", "a\tb", "á")) {
            assertThatThrownBy(() -> assignments.create("d", request, key)).isInstanceOf(ValidationException.class);
        }
        assertThat(http.capturedCount()).isZero();
        assertThat(assignments.create("d/x", request, "Case-Key").getId()).isEqualTo("assignment-1");
        assertThat(http.lastCaptured().getPath()).isEqualTo("/documents/d%2Fx/assignments");
        assertThat(http.lastCaptured().getMethod()).isEqualTo("POST");
        assertThat(http.lastCaptured().getIdempotencyKey()).isEqualTo("Case-Key");
        assertThat(http.lastCaptured().getJsonBody()).contains("\"require_signature_image\":true").doesNotContain("Case-Key");
        assertThatThrownBy(() -> assignments.create("d/x", request, "Case-Key"))
                .isInstanceOfSatisfying(com.assinafy.sdk.exceptions.ApiException.class, error -> {
                    assertThat(error.getStatusCode()).isEqualTo(409);
                    assertThat(error.getCode()).isEqualTo("IdempotencyKeyInUse");
                });
        assertThat(http.capturedCount()).isEqualTo(2);
    }

    @Test
    void validatesExpirationAndTextLimitsBeforeSending() {
        MockApiHttpClient http = new MockApiHttpClient();
        AssignmentResource assignments = new AssignmentResource(http, "acc");
        DocumentResource documents = new DocumentResource(http, "acc");
        SignerResource signers = new SignerResource(http, "acc");
        for (String expiration : List.of("not-a-date", "2030-13-01", "2020-01-01T00:00:00Z",
                java.time.Instant.now().plusSeconds(1800).toString())) {
            var request = CreateAssignmentRequest.builder().signers(List.of(SignerReference.ofId("s1")))
                    .expiresAt(expiration).build();
            assertThatThrownBy(() -> assignments.create("doc", request)).isInstanceOf(ValidationException.class);
            assertThatThrownBy(() -> assignments.resetExpiration("doc", "asg", expiration))
                    .isInstanceOf(ValidationException.class);
            var template = com.assinafy.sdk.request.CreateDocumentFromTemplateRequest.builder()
                    .signers(List.of(com.assinafy.sdk.request.TemplateSigner.builder().id("s1").roleId("r1").build()))
                    .expiresAt(expiration).build();
            assertThatThrownBy(() -> documents.createFromTemplate("template", template))
                    .isInstanceOf(ValidationException.class);
        }
        assertThatThrownBy(() -> documents.rename("doc", "x".repeat(256)))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> assignments.decline("doc", "asg", "code", "x".repeat(2001)))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> signers.declineMultiple("code", List.of("doc"), "x".repeat(2001)))
                .isInstanceOf(ValidationException.class);
        assertThat(http.capturedCount()).isZero();

        String unicodeName = "\uD83D\uDCC4".repeat(255);
        http.enqueue(200, "{\"status\":200,\"data\":{\"id\":\"doc\"}}");
        documents.rename("doc", unicodeName);
        assertThat(http.lastCaptured().getJsonBody()).contains(unicodeName);
        String futureWithOffset = java.time.OffsetDateTime.now(java.time.ZoneOffset.ofHours(3))
                .plusDays(2).toString();
        assertThat(BaseResource.requireExpiration(futureWithOffset)).isEqualTo(futureWithOffset);
        assertThat(BaseResource.requireExpiration("2099-01-01")).isEqualTo("2099-01-01");
        assertThat(BaseResource.requireExpiration("2099-01-01T12:30:00"))
                .isEqualTo("2099-01-01T12:30:00");
    }

    @Test
    void rejectsIncompatibleDeliveryMethodsForCreationAndEstimationBeforeSending() {
        MockApiHttpClient http = new MockApiHttpClient();
        AssignmentResource assignments = new AssignmentResource(http, "acc");
        DocumentResource documents = new DocumentResource(http, "acc");
        for (String verification : List.of("Email", "Whatsapp")) {
            String notification = "Email".equals(verification) ? "Whatsapp" : "Email";
            CreateAssignmentRequest request = CreateAssignmentRequest.builder().signers(List.of(
                    SignerReference.builder().id("s1").verificationMethod(verification)
                            .notificationMethods(List.of(notification)).build())).build();
            assertThatThrownBy(() -> assignments.create("doc", request))
                    .isInstanceOf(ValidationException.class).hasMessageContaining("must match");
            assertThatThrownBy(() -> assignments.estimateCost("doc", request))
                    .isInstanceOf(ValidationException.class).hasMessageContaining("must match");
            var template = com.assinafy.sdk.request.CreateDocumentFromTemplateRequest.builder()
                    .signers(List.of(com.assinafy.sdk.request.TemplateSigner.builder()
                            .id("s1").roleId("r1").verificationMethod(verification)
                            .notificationMethods(List.of(notification)).build())).build();
            assertThatThrownBy(() -> documents.createFromTemplate("template", template))
                    .isInstanceOf(ValidationException.class).hasMessageContaining("must match");
            assertThatThrownBy(() -> documents.estimateCostFromTemplate("template", template))
                    .isInstanceOf(ValidationException.class).hasMessageContaining("must match");
        }
        var multiple = CreateAssignmentRequest.builder().signers(List.of(SignerReference.builder()
                .id("s1").notificationMethods(List.of("Email", "Whatsapp")).build())).build();
        assertThatThrownBy(() -> assignments.create("doc", multiple))
                .isInstanceOf(ValidationException.class).hasMessageContaining("only one");
        assertThatThrownBy(() -> assignments.estimateCost("doc", multiple))
                .isInstanceOf(ValidationException.class).hasMessageContaining("only one");
        assertThat(http.capturedCount()).isZero();
    }

    @Test
    void digitalCertificateAllowsEitherSingleNotificationChannel() {
        for (String notification : List.of("Email", "Whatsapp")) {
            var request = CreateAssignmentRequest.builder().signers(List.of(SignerReference.builder()
                    .id("s1").verificationMethod("DigitalCertificate")
                    .notificationMethods(List.of(notification)).build())).build();
            assertThat(AssignmentResource.buildAssignmentPayload(request, false).get("signers"))
                    .isEqualTo(List.of(Map.of("id", "s1", "verification_method", "DigitalCertificate",
                            "notification_methods", List.of(notification))));
        }
    }

    @Test
    void buildPayloadNormalisesStringSignerIds() {
        CreateAssignmentRequest req = CreateAssignmentRequest.builder()
                .signers(List.of(SignerReference.ofId("a"), SignerReference.ofId("b")))
                .build();
        Map<String, Object> body = AssignmentResource.buildAssignmentPayload(req, false);

        assertThat(body.get("method")).isEqualTo("virtual");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> signers = (List<Map<String, Object>>) body.get("signers");
        assertThat(signers).hasSize(2);
        assertThat(signers.get(0).get("id")).isEqualTo("a");
        assertThat(signers.get(1).get("id")).isEqualTo("b");
    }

    @Test
    void buildPayloadIncludesOptionalFields() {
        String expiresAt = java.time.Instant.now().plusSeconds(86_400).toString();
        CreateAssignmentRequest req = CreateAssignmentRequest.builder()
                .signers(List.of(SignerReference.ofId("a")))
                .message("hi")
                .expiresAt(expiresAt)
                .copyReceivers(List.of("c"))
                .reminder("weekly").requireScrollToEnd(false).requireSignatureImage(false)
                .build();
        Map<String, Object> body = AssignmentResource.buildAssignmentPayload(req, false);

        assertThat(body.get("message")).isEqualTo("hi");
        assertThat(body.get("expires_at")).isEqualTo(expiresAt);
        assertThat(body).containsEntry("copy_receiver_ids", List.of("c")).doesNotContainKey("copy_receivers");
        assertThat(body).containsEntry("require_scroll_to_end", false).containsEntry("require_signature_image", false);
        assertThat(AssignmentResource.buildAssignmentPayload(req, true))
                .doesNotContainKeys("copy_receiver_ids", "require_scroll_to_end", "require_signature_image");
        assertThat(body.get("reminder")).isEqualTo("weekly");
    }

    @Test
    void buildPayloadOmitsNullOptionalFields() {
        CreateAssignmentRequest req = CreateAssignmentRequest.builder()
                .signers(List.of(SignerReference.ofId("a")))
                .build();
        Map<String, Object> body = AssignmentResource.buildAssignmentPayload(req, false);

        assertThat(body).doesNotContainKey("message");
        assertThat(body).doesNotContainKey("expires_at");
        assertThat(body).doesNotContainKeys("reminder", "require_scroll_to_end", "require_signature_image");
    }

    @Test
    void validatesReminderOnlyWhenCreating() {
        var request = CreateAssignmentRequest.builder().signers(List.of(SignerReference.ofId("a")))
                .reminder("hourly").build();

        assertThatThrownBy(() -> AssignmentResource.buildAssignmentPayload(request, false))
                .isInstanceOf(ValidationException.class).hasMessageContaining("daily or weekly");
        assertThat(AssignmentResource.buildAssignmentPayload(request, true)).doesNotContainKey("reminder");
    }

    @Test
    void buildPayloadThrowsOnEmptySigners() {
        CreateAssignmentRequest req = CreateAssignmentRequest.builder()
                .signers(List.of())
                .build();
        assertThatThrownBy(() -> AssignmentResource.buildAssignmentPayload(req, false))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void buildPayloadThrowsOnSignerWithoutIdWhenNotAllowed() {
        CreateAssignmentRequest req = CreateAssignmentRequest.builder()
                .signers(List.of(SignerReference.builder().verificationMethod("Email").build()))
                .build();
        assertThatThrownBy(() -> AssignmentResource.buildAssignmentPayload(req, false))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void buildPayloadAllowsSignersWithoutIdForEstimation() {
        SignerReference ref = SignerReference.builder().verificationMethod("Whatsapp").build();
        CreateAssignmentRequest req = CreateAssignmentRequest.builder()
                .signers(List.of(ref))
                .build();
        Map<String, Object> body = AssignmentResource.buildAssignmentPayload(req, true);

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> signers = (List<Map<String, Object>>) body.get("signers");
        assertThat(signers.get(0).get("verification_method")).isEqualTo("Whatsapp");
        assertThat(signers.get(0)).doesNotContainKey("id");
    }

    @Test
    void estimatePayloadAlwaysCarriesSigners() {
        // The API prices per signer in both modes and rejects a signer-less estimate.
        assertThatThrownBy(() -> AssignmentResource.buildAssignmentPayload(
                CreateAssignmentRequest.builder().build(), true))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("At least one signer");

        Map<String, Object> collect = AssignmentResource.buildAssignmentPayload(
                CreateAssignmentRequest.builder()
                        .method("collect")
                        .signers(List.of(SignerReference.builder()
                                .verificationMethod("Whatsapp").build()))
                        .entries(List.of(Map.of("page_id", "p1")))
                        .build(), true);
        assertThat(collect).containsOnlyKeys("method", "signers", "entries");
    }

    @Test
    void buildPayloadRequiresInputsForExplicitAssignmentMethod() {
        CreateAssignmentRequest collect = CreateAssignmentRequest.builder()
                .method("collect")
                .signers(List.of(SignerReference.ofId("s1")))
                .build();
        CreateAssignmentRequest virtualEstimate = CreateAssignmentRequest.builder()
                .method("virtual")
                .build();

        assertThatThrownBy(() -> AssignmentResource.buildAssignmentPayload(collect, false))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("entry");
        assertThatThrownBy(() -> AssignmentResource.buildAssignmentPayload(collect, true))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("entry");
        assertThatThrownBy(() -> AssignmentResource.buildAssignmentPayload(virtualEstimate, true))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("signer");
    }

    @Test
    void buildPayloadRejectsUnsupportedDeliveryMethods() {
        Map<String, Object> withNoNotifications = AssignmentResource.buildAssignmentPayload(
                CreateAssignmentRequest.builder().signers(List.of(SignerReference.builder()
                        .id("s1").notificationMethods(List.of()).build())).build(), false);
        assertThat(withNoNotifications.toString()).contains("notification_methods=[]");

        assertThatThrownBy(() -> AssignmentResource.buildAssignmentPayload(
                CreateAssignmentRequest.builder().signers(List.of(SignerReference.builder()
                        .id("s1").verificationMethod("Sms").build())).build(), false))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> AssignmentResource.buildAssignmentPayload(
                CreateAssignmentRequest.builder().signers(List.of(SignerReference.builder()
                        .id("s1").notificationMethods(List.of("Sms")).build())).build(), false))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> AssignmentResource.buildAssignmentPayload(
                CreateAssignmentRequest.builder().signers(List.of(SignerReference.builder()
                        .id("s1").notificationMethods(
                                java.util.Arrays.asList((String) null)).build())).build(), false))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void createPostsToDocumentAssignmentsWithNormalisedBody() {
        MockApiHttpClient mock = new MockApiHttpClient();
        mock.enqueue(200, ASSIGNMENT_RESPONSE);

        AssignmentResource resource = new AssignmentResource(mock, "acc");
        CreateAssignmentRequest req = CreateAssignmentRequest.builder()
                .signers(List.of(SignerReference.ofId("s1"), SignerReference.ofId("s2")))
                .build();

        Assignment result = resource.create("doc-1", req);

        assertThat(mock.lastCaptured().getMethod()).isEqualTo("POST");
        assertThat(mock.lastCaptured().getPath()).isEqualTo("/documents/doc-1/assignments");
        assertThat(result.getId()).isEqualTo("assignment-1");

        String body = mock.lastCaptured().getJsonBody();
        assertThat(body).contains("\"method\":\"virtual\"");
        assertThat(body).contains("\"id\":\"s1\"");
        assertThat(body).contains("\"id\":\"s2\"");
    }

    @Test
    void createRequiresNonblankIdInSuccessfulResponse() {
        MockApiHttpClient mock = new MockApiHttpClient()
                .enqueue(200, "{\"status\":200,\"data\":null}")
                .enqueue(200, "{\"status\":200,\"data\":{\"id\":\" \"}}");
        AssignmentResource resource = new AssignmentResource(mock, "acc");
        CreateAssignmentRequest request = CreateAssignmentRequest.builder()
                .signers(List.of(SignerReference.ofId("s1")))
                .build();

        assertThatThrownBy(() -> resource.create("doc-1", request))
                .isExactlyInstanceOf(AssinafyException.class)
                .hasMessageContaining("no assignment ID");
        assertThatThrownBy(() -> resource.create("doc-1", request))
                .isExactlyInstanceOf(AssinafyException.class)
                .hasMessageContaining("no assignment ID");
    }

    @Test
    void declineRequiresAccessCode() {
        MockApiHttpClient mock = new MockApiHttpClient();
        AssignmentResource resource = new AssignmentResource(mock, "acc");
        assertThatThrownBy(() -> resource.decline("doc", "asg", "", "no"))
                .isInstanceOf(ValidationException.class);
        assertThat(mock.capturedCount()).isZero();
    }

    @Test
    void declinePutsToRejectEndpointWithEncodedAccessCode() {
        MockApiHttpClient mock = new MockApiHttpClient();
        mock.enqueue(200, "{\"status\":200,\"data\":{}}");

        AssignmentResource resource = new AssignmentResource(mock, "acc");
        resource.decline("doc", "asg", "code with space", "no");

        assertThat(mock.lastCaptured().getMethod()).isEqualTo("PUT");
        assertThat(mock.lastCaptured().getPath())
                .isEqualTo("/documents/doc/assignments/asg/reject?signer-access-code=code+with+space");
        assertThat(mock.lastCaptured().getJsonBody()).contains("\"decline_reason\":\"no\"");
    }

    @Test
    void getWhatsappNotificationsGetsCorrectPath() {
        MockApiHttpClient mock = new MockApiHttpClient();
        mock.enqueue(200, "{\"status\":200,\"data\":[]}");
        AssignmentResource resource = new AssignmentResource(mock, "acc");
        resource.getWhatsappNotifications("doc", "asg");

        assertThat(mock.lastCaptured().getMethod()).isEqualTo("GET");
        assertThat(mock.lastCaptured().getPath())
                .isEqualTo("/documents/doc/assignments/asg/whatsapp-notifications");
    }

    @Test
    void resendNotificationRequiresAllThreeIds() {
        MockApiHttpClient mock = new MockApiHttpClient();
        AssignmentResource resource = new AssignmentResource(mock, "acc");

        assertThatThrownBy(() -> resource.resendNotification("", "a", "s"))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> resource.resendNotification("d", "", "s"))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> resource.resendNotification("d", "a", ""))
                .isInstanceOf(ValidationException.class);
        assertThat(mock.capturedCount()).isZero();
    }

    @Test
    void createParsesSigningUrlsAsArrayOfObjects() {
        // Regression: signing_urls is an array of {signer_id, url}; it must not be typed as a Map.
        MockApiHttpClient mock = new MockApiHttpClient();
        mock.enqueue(200, "{\"status\":200,\"data\":{\"id\":\"a1\",\"signing_urls\":"
                + "[{\"signer_id\":\"s1\",\"url\":\"https://app/sign/x\"}]}}");

        AssignmentResource resource = new AssignmentResource(mock, "acc");
        Assignment result = resource.create("doc-1", CreateAssignmentRequest.builder()
                .signers(List.of(SignerReference.ofId("s1")))
                .build());

        assertThat(result.getSigningUrls()).hasSize(1);
        assertThat(result.getSigningUrls().get(0).getSignerId()).isEqualTo("s1");
        assertThat(result.getSigningUrls().get(0).getUrl()).isEqualTo("https://app/sign/x");
    }

    @Test
    void resetExpirationAcceptsNullToClearExpiration() {
        MockApiHttpClient mock = new MockApiHttpClient();
        mock.enqueue(200, ASSIGNMENT_RESPONSE);

        AssignmentResource resource = new AssignmentResource(mock, "acc");
        resource.resetExpiration("doc", "asg", null); // must not throw NullPointerException

        assertThat(mock.lastCaptured().getMethod()).isEqualTo("PUT");
        assertThat(mock.lastCaptured().getPath())
                .isEqualTo("/documents/doc/assignments/asg/reset-expiration");
        assertThat(mock.lastCaptured().getJsonBody()).isEqualTo("{\"expires_at\":null}");
    }

    @Test
    void declineRequiresReason() {
        MockApiHttpClient mock = new MockApiHttpClient();
        AssignmentResource resource = new AssignmentResource(mock, "acc");
        assertThatThrownBy(() -> resource.decline("doc", "asg", "code", ""))
                .isInstanceOf(ValidationException.class);
        assertThat(mock.capturedCount()).isZero();
    }

    @Test
    void buildPayloadIncludesStepForSequentialSigning() {
        CreateAssignmentRequest req = CreateAssignmentRequest.builder()
                .signers(List.of(
                        SignerReference.builder().id("s1").step(1).build(),
                        SignerReference.builder().id("s2").step(2)
                                .verificationMethod("DigitalCertificate").build()))
                .build();
        Map<String, Object> body = AssignmentResource.buildAssignmentPayload(req, false);

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> signers = (List<Map<String, Object>>) body.get("signers");
        assertThat(signers).extracting(signer -> signer.get("step")).containsExactly(1, 2);
    }

    @Test
    void buildPayloadRejectsInvalidSignerStepSequences() {
        assertThatThrownBy(() -> AssignmentResource.buildAssignmentPayload(
                CreateAssignmentRequest.builder().signers(List.of(
                        SignerReference.builder().id("s1").step(1).build(),
                        SignerReference.ofId("s2"))).build(), false))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Every signer");
        assertThatThrownBy(() -> AssignmentResource.buildAssignmentPayload(
                CreateAssignmentRequest.builder().signers(List.of(
                        SignerReference.builder().id("s1").step(1).build(),
                        SignerReference.builder().id("s2").step(3).build())).build(), false))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("contiguous");
        assertThatThrownBy(() -> AssignmentResource.buildAssignmentPayload(
                CreateAssignmentRequest.builder().signers(List.of(
                        SignerReference.builder().id("s1").step(1)
                                .verificationMethod("DigitalCertificate").build(),
                        SignerReference.builder().id("s2").step(1).build())).build(), false))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("alone");
        assertThatThrownBy(() -> AssignmentResource.buildAssignmentPayload(
                CreateAssignmentRequest.builder().signers(List.of(
                        SignerReference.builder().id("s1").step(0).build())).build(), false))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("positive");
    }

    private static List<Object> placedField(String signer) {
        return List.of(Map.of("page_id", "p", "fields", List.of(Map.of(
                "field_id", "f", "signer_id", signer, "display_settings",
                Map.of("left", 0, "top", 0, "width", 100, "height", 30, "fontSize", 12)))));
    }

    @Test
    void directCollectInfersSignersButScheduledSendsAndEstimatesRequireThem() {
        var request = CreateAssignmentRequest.builder().method("collect").entries(placedField("s")).build();
        var http = new MockApiHttpClient().enqueue(200, ASSIGNMENT_RESPONSE);
        var assignments = new AssignmentResource(http);
        assertThatThrownBy(() -> assignments.estimateCost("d", request)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new ScheduledSendResource(http, "a").createAssignment(
                "d", request, java.time.Instant.now().plusSeconds(86400))).isInstanceOf(ValidationException.class);
        assertThat(http.capturedCount()).isZero();
        assertThat(assignments.create("d", request).getId()).isEqualTo("assignment-1");
        assertThat(http.lastCaptured().getMethod()).isEqualTo("POST");
        assertThat(http.lastCaptured().getPath()).isEqualTo("/documents/d/assignments");
        assertThat(http.lastCaptured().getJsonBody()).contains("\"signer_id\":\"s\"", "\"method\":\"collect\"")
                .doesNotContain("\"signers\"");
    }

    @Test
    void collectRejectsMissingFieldsAndMismatchedOrDuplicateSignersBeforeSending() {
        var http = new MockApiHttpClient();
        var assignments = new AssignmentResource(http);
        var request = CreateAssignmentRequest.builder().method("collect")
                .entries(List.of(Map.of("page_id", "p", "fields", List.of()))).build();
        assertThatThrownBy(() -> assignments.create("d", request)).isInstanceOf(ValidationException.class);
        request.setEntries(placedField("s"));
        request.setSigners(List.of(SignerReference.ofId("other")));
        assertThatThrownBy(() -> assignments.create("d", request)).isInstanceOf(ValidationException.class);
        request.setSigners(List.of(SignerReference.ofId("s"), SignerReference.ofId("s")));
        assertThatThrownBy(() -> assignments.create("d", request)).isInstanceOf(ValidationException.class);
        assertThat(http.capturedCount()).isZero();
    }

    @Test
    void buildPayloadAcceptsOnlyTheDocumentedMethodVocabulary() {
        for (AssignmentMethod method : AssignmentMethod.values()) {
            CreateAssignmentRequest request = CreateAssignmentRequest.builder()
                    .method(method.getValue())
                    .signers(List.of(SignerReference.ofId("s1")))
                    .entries(placedField("s1"))
                    .build();
            assertThat(AssignmentResource.buildAssignmentPayload(request, false))
                    .containsEntry("method", method.getValue());
        }
        assertThatThrownBy(() -> AssignmentResource.buildAssignmentPayload(
                CreateAssignmentRequest.builder().method("Virtual")
                        .signers(List.of(SignerReference.ofId("s1"))).build(), false))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("virtual or collect");
    }

    @Test
    void buildPayloadRejectsUndocumentedDeliveryMethods() {
        assertThatThrownBy(() -> AssignmentResource.buildAssignmentPayload(
                CreateAssignmentRequest.builder().signers(List.of(
                        SignerReference.builder().id("s1").verificationMethod("Sms").build())).build(), false))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Verification method");
        assertThatThrownBy(() -> AssignmentResource.buildAssignmentPayload(
                CreateAssignmentRequest.builder().signers(List.of(
                        SignerReference.builder().id("s1")
                                .notificationMethods(List.of("Sms")).build())).build(), false))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Notification methods");
    }

    @Test
    void getWhatsappNotificationsReturnsList() {
        MockApiHttpClient mock = new MockApiHttpClient();
        mock.enqueue(200, "{\"status\":200,\"data\":[{\"signer_id\":\"s1\",\"sent_at\":\"2026-01-01T00:00:00Z\"}]}");

        AssignmentResource resource = new AssignmentResource(mock, "acc");
        List<Map<String, Object>> result = resource.getWhatsappNotifications("doc", "asg");

        assertThat(mock.lastCaptured().getMethod()).isEqualTo("GET");
        assertThat(result).hasSize(1);
        assertThat(result.get(0).get("signer_id")).isEqualTo("s1");
    }

    @Test
    void estimateCostAcceptsSignerDescriptorsWithoutIds() {
        MockApiHttpClient mock = new MockApiHttpClient();
        mock.enqueue(200, "{\"status\":200,\"data\":{\"total_credits\":0.45}}");

        AssignmentResource resource = new AssignmentResource(mock, "acc");
        SignerReference ref = SignerReference.builder().verificationMethod("Whatsapp").build();
        CreateAssignmentRequest req = CreateAssignmentRequest.builder()
                .signers(List.of(ref))
                .build();

        resource.estimateCost("doc-1", req);

        assertThat(mock.lastCaptured().getMethod()).isEqualTo("POST");
        assertThat(mock.lastCaptured().getPath())
                .isEqualTo("/documents/doc-1/assignments/estimate-cost");
        String body = mock.lastCaptured().getJsonBody();
        assertThat(body).contains("\"verification_method\":\"Whatsapp\"");
        assertThat(body).doesNotContain("\"id\"");
    }

    @Test
    void estimateCostPreservesSignerIdentityOrderAndEmbedding() {
        MockApiHttpClient mock = new MockApiHttpClient();
        mock.enqueue(200, "{\"status\":200,\"data\":{\"total_credits\":0.45}}");
        AssignmentResource resource = new AssignmentResource(mock, "acc");
        CreateAssignmentRequest request = CreateAssignmentRequest.builder()
                .signers(List.of(SignerReference.builder()
                        .id("s1").step(1).embedded(true).verificationMethod("Email").build()))
                .build();

        resource.estimateCost("doc-1", request);

        assertThat(mock.lastCaptured().getJsonBody())
                .contains("\"verification_method\":\"Email\"")
                .contains("\"id\":\"s1\"", "\"step\":1", "\"embedded\":true");
    }

    @Test
    void bypassVerificationIsSentWithoutNotification() {
        MockApiHttpClient mock = new MockApiHttpClient();
        mock.enqueue(200, "{\"status\":200,\"data\":{\"id\":\"a1\"}}");
        AssignmentResource resource = new AssignmentResource(mock, "acc");

        resource.create("doc-1", CreateAssignmentRequest.builder().method("virtual")
                .signers(List.of(SignerReference.builder().id("s1").verificationMethod("Bypass")
                        .notificationMethods(List.of()).build()))
                .build());

        assertThat(mock.lastCaptured().getPath()).isEqualTo("/documents/doc-1/assignments");
        assertThat(mock.lastCaptured().getJsonBody())
                .contains("\"verification_method\":\"Bypass\"", "\"notification_methods\":[]");
    }

    @Test
    void bypassChannelIsAcceptedOnlyForBypassSigners() {
        MockApiHttpClient mock = new MockApiHttpClient();
        AssignmentResource resource = new AssignmentResource(mock, "acc");
        for (String channel : List.of("Bypass", "Email", "Whatsapp")) {
            mock.enqueue(200, "{\"status\":200,\"data\":{\"total_credits\":0}}");
            resource.estimateCost("doc-1", CreateAssignmentRequest.builder().method("virtual")
                    .signers(List.of(SignerReference.builder().verificationMethod("Bypass")
                            .notificationMethods(List.of(channel)).build()))
                    .build());
            assertThat(mock.lastCaptured().getJsonBody()).contains("\"notification_methods\":[\"" + channel + "\"]");
        }
        for (String verification : List.of("Email", "Whatsapp", "DigitalCertificate", "IdDocumentFaceMatchBasic")) {
            assertThatThrownBy(() -> resource.estimateCost("doc-1", CreateAssignmentRequest.builder().method("virtual")
                    .signers(List.of(SignerReference.builder().verificationMethod(verification)
                            .notificationMethods(List.of("Bypass")).build()))
                    .build()))
                    .isInstanceOf(ValidationException.class);
        }
        assertThat(mock.capturedCount()).isEqualTo(3);
    }

    @Test
    void collectEstimateSendsSignersAlongsideEntries() {
        MockApiHttpClient mock = new MockApiHttpClient();
        mock.enqueue(200, "{\"status\":200,\"data\":{\"total_credits\":2}}");
        AssignmentResource resource = new AssignmentResource(mock, "acc");
        CreateAssignmentRequest request = CreateAssignmentRequest.builder()
                .method("collect")
                .signers(List.of(SignerReference.builder()
                        .verificationMethod("Email").build()))
                .entries(List.of(Map.of("page_id", "p1")))
                .build();

        resource.estimateCost("doc-1", request);

        // collect is priced per signer too, so the channels must reach the API.
        assertThat(mock.lastCaptured().getJsonBody())
                .contains("\"verification_method\":\"Email\"")
                .contains("\"entries\"");
    }

    @Test
    void everyEstimateRequiresAtLeastOneSigner() {
        MockApiHttpClient mock = new MockApiHttpClient();
        AssignmentResource resource = new AssignmentResource(mock, "acc");

        // The API refuses a signer-less estimate in either mode.
        assertThatThrownBy(() -> resource.estimateCost("doc-1", CreateAssignmentRequest.builder()
                .method("collect").entries(List.of(Map.of("page_id", "p1"))).build()))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("At least one signer");
        assertThatThrownBy(() -> resource.estimateCost("doc-1",
                CreateAssignmentRequest.builder().method("virtual").build()))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("At least one signer");
        assertThat(mock.capturedCount()).isZero();
    }
}
