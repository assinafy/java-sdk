package com.assinafy.sdk.resources;

import com.assinafy.sdk.exceptions.ValidationException;
import com.assinafy.sdk.helper.MockApiHttpClient;
import com.assinafy.sdk.request.CreateAssignmentRequest;
import com.assinafy.sdk.request.SignerReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.assertj.core.api.Assertions.*;

class DocumentDeliveryTest {
    @Test
    void oneCertificateCanCoverTwoCapacitiesInOneStep() throws Exception {
        var signers = List.of("Party", "Witness").stream().map(capacity -> SignerReference.builder()
                .id("s").verificationMethod("DigitalCertificate").step(1).signAs(capacity).build()).toList();
        var request = CreateAssignmentRequest.builder().signers(signers).build();
        var http = new MockApiHttpClient().enqueue(200, "{\"status\":200,\"data\":{}}")
                .enqueue(200, "{\"status\":200,\"data\":{\"id\":\"a\"}}");
        var resource = new AssignmentResource(http);
        resource.estimateCost("d", request);
        resource.create("d", request);
        var mapper = new ObjectMapper();
        var expected = mapper.readTree("""
                [{"id":"s","step":1,"verification_method":"DigitalCertificate","sign_as":"Party"},
                 {"id":"s","step":1,"verification_method":"DigitalCertificate","sign_as":"Witness"}]
                """);
        for (var call : http.getCaptured()) {
            assertThat(mapper.readTree(call.getJsonBody()).get("signers")).isEqualTo(expected);
        }
    }

    @Test
    void rejectsMismatchedOrExcessCapacitiesLocally() {
        var http = new MockApiHttpClient();
        var resource = new AssignmentResource(http);
        var first = SignerReference.builder().id("s").signAs("Party").build();
        var second = SignerReference.builder().id("s").signAs("Witness").build();
        for (var signers : List.of(List.of(first, first), List.of(first, second, first),
                List.of(first, SignerReference.ofId("s")),
                List.of(first, SignerReference.builder().id("S ").signAs("Witness").build()),
                List.of(first, SignerReference.builder().id("s").signAs("Witness").embedded(true).build()),
                List.of(first, SignerReference.builder().id("s").signAs("Witness").step(1).build()))) {
            var request = CreateAssignmentRequest.builder().signers(signers).build();
            assertThatThrownBy(() -> resource.create("d", request)).isInstanceOf(ValidationException.class);
        }
        assertThat(http.capturedCount()).isZero();
    }

    @Test
    void collectRequiresAFieldForEachCapacityIncludingOnEstimates() {
        var signers = List.of("Party", "Witness").stream().map(capacity ->
                SignerReference.builder().id("s").signAs(capacity).build()).toList();
        var request = CreateAssignmentRequest.builder().method("collect").signers(signers).build();
        var http = new MockApiHttpClient().enqueue(200, "{\"status\":200,\"data\":{\"id\":\"a\"}}");
        var resource = new AssignmentResource(http);
        var geometry = Map.of("left", 0, "top", 0, "width", 10, "height", 15, "fontSize", 12);
        var fields = signers.stream().map(s -> Map.of("signer_id", "s", "field_id", "f",
                "display_settings", geometry, "sign_as", s.getSignAs())).toList();
        request.setEntries(List.of(Map.of("page_id", "p", "fields", List.of(fields.getFirst()))));
        assertThatThrownBy(() -> resource.create("d", request)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> resource.estimateCost("d", request)).isInstanceOf(ValidationException.class);
        request.setEntries(List.of(Map.of("page_id", "p", "fields",
                List.of(fields.getFirst(), fields.getLast(), Map.of("signer_id", List.of("s"))))));
        assertThatThrownBy(() -> resource.estimateCost("d", request))
                .isInstanceOf(ValidationException.class).hasMessageContaining("signer_id");
        assertThat(http.capturedCount()).isZero();
        request.setEntries(List.of(Map.of("page_id", "p", "fields", fields)));
        resource.create("d", request);
        assertThat(http.lastCaptured().getJsonBody()).contains("\"sign_as\":\"Witness\"", "\"sign_as\":\"Party\"");
    }

    @Test
    void collectEstimateMatchesNumericFieldIdsToBothCapacities() {
        var signers = List.of("Party", "Witness").stream().map(capacity ->
                SignerReference.builder().id("123").signAs(capacity).build()).toList();
        var fields = signers.stream().map(s -> Map.of("signer_id", 123, "sign_as", s.getSignAs())).toList();
        var request = CreateAssignmentRequest.builder().method("collect").signers(signers)
                .entries(List.of(Map.of("page_id", "p", "fields", fields))).build();
        var http = new MockApiHttpClient().enqueue(200, "{\"status\":200,\"data\":{}}");
        new AssignmentResource(http).estimateCost("d", request);
        assertThat(http.lastCaptured().getJsonBody()).contains("\"signer_id\":123");
    }

    @Test
    void capacitiesAreValidatedAndIncludedInCreationAndEstimates() throws Exception {
        for (String capacity : SigningRules.SIGNER_CAPACITIES) {
            var http = new MockApiHttpClient().enqueue(200, "{\"status\":200,\"data\":{\"id\":\"assignment\"}}")
                    .enqueue(200, "{\"status\":200,\"data\":{}}");
            var resource = new AssignmentResource(http);
            var request = CreateAssignmentRequest.builder().signers(List.of(SignerReference.builder()
                    .id("signer").signAs(capacity).build())).build();
            resource.create("doc", request);
            resource.estimateCost("doc", request);
            var mapper = new ObjectMapper();
            for (var call : http.getCaptured()) {
                assertThat(mapper.readTree(call.getJsonBody()).get("signers").get(0).get("sign_as").asText()).isEqualTo(capacity);
            }
            assertThat(mapper.readTree(http.lastCaptured().getJsonBody()).get("signers").get(0).get("id").asText()).isEqualTo("signer");
        }
        var http = new MockApiHttpClient();
        var request = CreateAssignmentRequest.builder().signers(List.of(SignerReference.builder().id("s").signAs("witness").build())).build();
        assertThatThrownBy(() -> new AssignmentResource(http).create("doc", request)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new AssignmentResource(http).estimateCost("doc", request)).isInstanceOf(ValidationException.class);
        assertThat(http.capturedCount()).isZero();
    }

    @Test
    void readsCapacitiesAndNullableNotificationDeliveryTimes() {
        var http = new MockApiHttpClient().enqueue(200, "{\"status\":200,\"data\":[{\"signer_id\":\"s\",\"sign_as\":\"Witness\"}]}")
                .enqueue(200, """
                    {"status":200,"data":[{"signer_id":"s","notification_history":[
                    {"event":"signature_request","delivered_at":"2026-12-01T12:00:00Z","opened_at":null}]}]}
                    """);
        var resource = new AssignmentResource(http);
        assertThat(resource.signerCapacities("d/a").getFirst().getSignAs()).isEqualTo("Witness");
        assertThat(http.lastCaptured().getPath()).isEqualTo("/documents/d%2Fa/signer-capacities");
        var history = resource.notificationHistory("d/a").getFirst();
        assertThat(http.lastCaptured().getPath()).isEqualTo("/documents/d%2Fa/notification-history");
        assertThat(history.getSignerId()).isEqualTo("s");
        assertThat(history.getNotificationHistory().getFirst().getDeliveredAt()).isEqualTo("2026-12-01T12:00:00Z");
        assertThat(history.getNotificationHistory().getFirst().getOpenedAt()).isNull();
    }

    @Test
    void watchersCanBeReadDeduplicatedAndCleared() {
        var http = new MockApiHttpClient().enqueue(200, "{\"status\":200,\"data\":[{\"id\":\"s\"}]}")
                .enqueue(200, "{\"status\":200,\"data\":[{\"id\":\"s\"}]}")
                .enqueue(200, "{\"status\":200,\"data\":[]}");
        var resource = new DocumentResource(http, "account");
        assertThat(resource.listWatchers("d/a").getFirst().getId()).isEqualTo("s");
        assertThat(http.lastCaptured().getPath()).isEqualTo("/documents/d%2Fa/watchers");
        resource.setWatchers("d/a", List.of("s", "s"));
        assertThat(http.lastCaptured().getMethod()).isEqualTo("PUT");
        assertThat(http.lastCaptured().getPath()).isEqualTo("/documents/d%2Fa/watchers");
        assertThat(http.lastCaptured().getJsonBody()).isEqualTo("{\"watcher_ids\":[\"s\"]}");
        assertThat(resource.setWatchers("doc", List.of())).isEmpty();
        assertThat(http.lastCaptured().getJsonBody()).isEqualTo("{\"watcher_ids\":[]}");
        assertThatThrownBy(() -> resource.setWatchers("doc", null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> resource.setWatchers("doc", List.of(" "))).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> resource.setWatchers("doc", java.util.stream.IntStream.range(0, 11).mapToObj(String::valueOf).toList()))
                .isInstanceOf(ValidationException.class);
        assertThat(http.capturedCount()).isEqualTo(3);
    }

    @Test
    void estimatesEnvelopeReminderWithoutSendingOne() {
        var http = new MockApiHttpClient().enqueue(200, "{\"status\":200,\"data\":{\"total\":0,\"has_sufficient_credits\":true}}");
        var result = new EnvelopeResource(http, "a/b").estimateResendCost("e/a", "s/a");
        assertThat(result.getTotal()).isEqualByComparingTo("0");
        assertThat(http.lastCaptured().getPath()).isEqualTo("/accounts/a%2Fb/envelopes/e%2Fa/signers/s%2Fa/estimate-resend-cost");
        assertThat(http.lastCaptured().getMethod()).isEqualTo("POST");
        assertThat(http.lastCaptured().getJsonBody()).isNull();
    }
}
