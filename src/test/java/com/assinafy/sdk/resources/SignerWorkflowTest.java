package com.assinafy.sdk.resources;

import com.assinafy.sdk.AssinafyClient;
import com.assinafy.sdk.AssinafyClientOptions;
import com.assinafy.sdk.exceptions.ApiException;
import com.assinafy.sdk.exceptions.NetworkException;
import com.assinafy.sdk.exceptions.ValidationException;
import com.assinafy.sdk.helper.MockApiHttpClient;
import com.assinafy.sdk.models.Document;
import com.assinafy.sdk.request.ApproverReference;
import com.assinafy.sdk.request.CreateAssignmentRequest;
import com.assinafy.sdk.request.CreateSignerRequest;
import com.assinafy.sdk.request.SignerReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

class SignerWorkflowTest {
    private static final String SUCCESS = "{\"status\":200,\"message\":\"\",\"data\":[]}";
    private static final String PREVIEW = """
            {"documents":[{"id":"b","name":"Terms.pdf"},{"id":"a","name":null}],
             "channels":["Email"],"credits":0,"extra":true}
            """;
    private final MockApiHttpClient http = new MockApiHttpClient();
    private final AssignmentResource assignments = new AssignmentResource(http);
    private final SignerResource signers = new SignerResource(http);
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void participantAndSenderWorkflowsKeepCredentialsSeparateOverHttp() throws Exception {
        try (MockWebServer server = new MockWebServer()) {
            server.start();
            for (String data : List.of("{\"role\":\"approver\",\"handoff\":null}", "[]",
                    "{\"role\":\"signer\",\"handoff\":" + PREVIEW + "}", "[]", PREVIEW, "[]")) {
                server.enqueue(new MockResponse.Builder().code(200)
                        .body("{\"status\":200,\"message\":\"\",\"data\":" + data + "}").build());
            }
            var client = new AssinafyClient(AssinafyClientOptions.builder()
                    .baseUrl(server.url("/v1").toString()).apiKey("workspace").build());
            var participants = client.signers();
            assertThat(participants.getWorkflow("review").role()).isEqualTo("approver");
            participants.approve("review", true);
            var scope = participants.getWorkflow("recipient").handoff();
            participants.handoff("recipient", scope.documents().stream().map(Document::getId).toList(),
                    CreateSignerRequest.builder().fullName("New").email("new@example.invalid").build(), "Moved");

            var sender = client.assignments();
            var preview = sender.previewReplacement("b", "other");
            sender.replaceSigner("b", "other", "replacement",
                    preview.documents().stream().map(Document::getId).toList(), "Moved", preview.credits());

            assertThat(server.getRequestCount()).isEqualTo(6);
            for (String code : List.of("review", "review", "recipient", "recipient")) {
                var request = server.takeRequest();
                assertThat(request.getUrl().queryParameter("signer-access-code")).isEqualTo(code);
                assertThat(request.getHeaders().get("X-Api-Key")).isNull();
            }
            for (String method : List.of("GET", "POST")) {
                var request = server.takeRequest();
                assertThat(request.getMethod()).isEqualTo(method);
                assertThat(request.getUrl().query()).isNull();
                assertThat(request.getHeaders().get("X-Api-Key")).isEqualTo("workspace");
            }
        }
    }

    @Test
    void pricesAndSendsTheSameReviewersWithoutChangingSigners() throws IOException {
        http.enqueue(200, "{\"status\":200,\"data\":{\"total_credits\":0.4}}")
                .enqueue(200, "{\"status\":200,\"data\":{\"id\":\"assignment\",\"signing_urls\":[{\"signer_id\":\"r\"}]}}");
        var request = CreateAssignmentRequest.builder().method("virtual").signers(List.of(SignerReference.ofId("s")))
                .approvers(List.of(new ApproverReference("r", null), new ApproverReference("w", "Whatsapp")))
                .allowHandoff(false).build();
        assertThat(assignments.estimateCostTyped("d", request).getTotalCredits()).isEqualByComparingTo("0.4");
        assertThat(assignments.create("d", request).getSigningUrls().getFirst().getSignerId()).isEqualTo("r");
        for (var sent : http.getCaptured()) {
            assertThat(sent.getMethod()).isEqualTo("POST");
            assertThat(json.readTree(sent.getJsonBody())).isEqualTo(json.readTree("""
                    {"method":"virtual","signers":[{"id":"s"}],"allow_handoff":false,
                     "approvers":[{"id":"r"},{"id":"w","verification_method":"Whatsapp"}]}
                    """));
        }
    }

    @Test
    void rejectsInvalidReviewsBeforeSendingOrPricing() {
        var r = new ApproverReference("r", "Email");
        var request = CreateAssignmentRequest.builder().signers(List.of(SignerReference.ofId("s"))).build();
        for (var list : List.of(List.of(r, r), Arrays.asList(r, null), List.of(new ApproverReference(" ", null)),
                List.of(new ApproverReference("S", null)), List.of(new ApproverReference("a", "Bypass")))) {
            request.setApprovers(list);
            assertThatThrownBy(() -> assignments.create("d", request)).isInstanceOf(ValidationException.class);
            assertThatThrownBy(() -> assignments.estimateCost("d", request)).isInstanceOf(ValidationException.class);
        }
        request.setApprovers(List.of(r));
        request.setSigners(List.of(new SignerReference()));
        assertThatThrownBy(() -> assignments.estimateCost("d", request)).isInstanceOf(ValidationException.class);
        request.setMethod("collect");
        request.setSigners(List.of(SignerReference.ofId("s")));
        var geometry = Map.of("top", 0, "left", 0, "width", 1, "height", 1, "fontSize", 1);
        request.setEntries(List.of(Map.of("page_id", "p", "fields", List.of(
                Map.of("signer_id", "s", "field_id", "f", "display_settings", geometry),
                Map.of("signer_id", "r", "field_id", "f", "display_settings", geometry)))));
        assertThatThrownBy(() -> assignments.create("d", request)).isInstanceOf(ValidationException.class);
        assertThat(http.capturedCount()).isZero();
    }

    @Test
    void approvalUsesParticipantCodeAndOptionalScrollDeclaration() {
        http.enqueue(200, "{\"status\":200,\"data\":{\"role\":\"approver\",\"handoff\":null}}")
                .enqueue(200, SUCCESS).enqueue(200, SUCCESS);
        var reviewer = signers.getWorkflow("c+");
        assertThat(reviewer.role()).isEqualTo("approver");
        assertThat(reviewer.handoff()).isNull();
        assertThat(http.lastCaptured().getMethod()).isEqualTo("GET");
        assertThat(http.lastCaptured().getPath()).isEqualTo("/signers/workflow?signer-access-code=c%2B");
        signers.approve("a");
        assertThat(http.lastCaptured().getJsonBody()).isEqualTo("{}");
        signers.approve("c+", true);
        assertThat(http.lastCaptured().getMethod()).isEqualTo("POST");
        assertThat(http.lastCaptured().getPath()).isEqualTo("/signers/approve?signer-access-code=c%2B");
        assertThat(http.lastCaptured().getJsonBody()).isEqualTo("{\"scrolled_to_end\":true}");
    }

    @Test
    void handoffUsesWorkflowOrderAndOnlySuppliedChannels() throws IOException {
        http.enqueue(200, "{\"status\":200,\"data\":{\"current_signer\":{\"role\":\"signer\",\"allow_handoff\":false}}}")
                .enqueue(200, "{\"status\":200,\"data\":{\"role\":\"signer\",\"handoff\":" + PREVIEW + "}}")
                .enqueue(200, SUCCESS).enqueue(200, SUCCESS);
        var current = assignments.getForSignerTyped("s").getCurrentSigner();
        assertThat(current.getRole()).isEqualTo("signer");
        assertThat(current.getAllowHandoff()).isFalse();
        var scope = signers.getWorkflow("c").handoff();
        assertThat(scope.channels()).containsExactly("Email");
        var ids = scope.documents().stream().map(Document::getId).toList();
        signers.handoff("c+", ids, CreateSignerRequest.builder().fullName("New").email("new@example.invalid").build(), "Moved");
        assertThat(http.lastCaptured().getMethod()).isEqualTo("POST");
        assertThat(http.lastCaptured().getPath()).isEqualTo("/signers/handoff?signer-access-code=c%2B");
        assertThat(json.readTree(http.lastCaptured().getJsonBody())).isEqualTo(json.readTree("""
                {"document_ids":["b","a"],"reason":"Moved","full_name":"New","email":"new@example.invalid"}
                """));
        signers.handoff("other", List.of("d"), CreateSignerRequest.builder().fullName("New")
                .whatsappPhoneNumber("+15555550123").build(), "Moved");
        assertThat(http.lastCaptured().getJsonBody()).contains("\"whatsapp_phone_number\":\"+15555550123\"").doesNotContain("email");
    }

    @Test
    void senderUsesEncodedPreviewPathAndPreservesZeroCeilingAndDocumentOrder() throws IOException {
        http.enqueue(200, "{\"status\":200,\"data\":" + PREVIEW + "}").enqueue(200, SUCCESS).enqueue(200, SUCCESS);
        String path = "/documents/b%2Fc/signers/s%3F/replacement";
        var scope = assignments.previewReplacement("b/c", "s?");
        assertThat(http.lastCaptured().getMethod()).isEqualTo("GET");
        assertThat(http.lastCaptured().getPath()).isEqualTo(path);
        assertThat(scope.documents().getLast().getName()).isNull();
        var ids = scope.documents().stream().map(Document::getId).toList();
        assignments.replaceSigner("b/c", "s?", "new", ids, "Moved", scope.credits());
        assertThat(http.lastCaptured().getMethod()).isEqualTo("POST");
        assertThat(http.lastCaptured().getPath()).isEqualTo(path);
        assertThat(json.readTree(http.lastCaptured().getJsonBody())).isEqualTo(json.readTree("""
                {"document_ids":["b","a"],"reason":"Moved","signer_id":"new","max_total_credits":0}
                """));
        assignments.replaceSigner("d", "s", "new", List.of("d"), "😀".repeat(255), null);
        assertThat(http.lastCaptured().getJsonBody()).doesNotContain("max_total_credits");
    }

    @Test
    void invalidContactsScopesAndPricesNeverReachTheTransport() {
        assertThatThrownBy(() -> signers.getWorkflow(" ")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> signers.approve(null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> assignments.previewReplacement("..", "s")).isInstanceOf(ValidationException.class);
        for (var ids : List.of(List.<String>of(), List.of("d", "d"), List.of(" "), Arrays.asList("d", null))) {
            assertThatThrownBy(() -> assignments.replaceSigner("d", "s", "x", ids, "R", null))
                    .isInstanceOf(ValidationException.class);
        }
        var ids = List.of("d");
        assertThatThrownBy(() -> assignments.replaceSigner("d", "s", "s", ids, "R", null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> assignments.replaceSigner("d", "s", "x", ids, "R", BigDecimal.ONE.negate()))
                .isInstanceOf(ValidationException.class);
        var recipient = CreateSignerRequest.builder().fullName("Name").build();
        for (String email : new String[]{null, "invalid"}) {
            recipient.setEmail(email);
            assertThatThrownBy(() -> signers.handoff("c", ids, recipient, "R")).isInstanceOf(ValidationException.class);
        }
        recipient.setEmail("new@example.invalid");
        for (String reason : new String[]{" ", "😀".repeat(256)}) {
            assertThatThrownBy(() -> signers.handoff("c", ids, recipient, reason)).isInstanceOf(ValidationException.class);
        }
        recipient.setGovernmentId("unsupported");
        assertThatThrownBy(() -> signers.handoff("c", ids, recipient, "R")).isInstanceOf(ValidationException.class);
        assertThat(http.capturedCount()).isZero();
    }

    @Test
    void surfacesConflictsClosedAccessAndUncertainOutcomes() {
        http.enqueue(200, "{\"status\":409,\"message\":\"Changed\"}").enqueue(410, "{}")
                .enqueueFailure(new IOException("lost response"));
        assertThatThrownBy(() -> assignments.replaceSigner("d", "s", "x", List.of("d"), "R", null))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatusCode()).isEqualTo(409));
        assertThatThrownBy(() -> signers.getWorkflow("old"))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatusCode()).isEqualTo(410));
        assertThatThrownBy(() -> signers.approve("c")).isInstanceOf(NetworkException.class);
        assertThat(http.capturedCount()).isEqualTo(3);
    }
}
