package com.assinafy.sdk.resources;

import com.assinafy.sdk.exceptions.ApiException;
import com.assinafy.sdk.exceptions.ValidationException;
import com.assinafy.sdk.helper.MockApiHttpClient;
import com.assinafy.sdk.request.CreateAssignmentRequest;
import com.assinafy.sdk.request.CreateDocumentFromTemplateRequest;
import com.assinafy.sdk.request.ListParams;
import com.assinafy.sdk.request.SignerReference;
import com.assinafy.sdk.request.TemplateSigner;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

class CurrentApiContractTest {
    @Test
    void templateTagNamesUseTheDocumentLimitWithoutRewritingTheRequest() {
        var http = new MockApiHttpClient().enqueue(200, "{\"status\":200,\"data\":{\"id\":\"d\"}}");
        var documents = new DocumentResource(http, "account");
        var request = CreateDocumentFromTemplateRequest.builder()
                .signers(List.of(TemplateSigner.builder().roleId("r").id("s").build()))
                .tags(List.of("x".repeat(65))).build();
        assertThatThrownBy(() -> documents.createFromTemplate("t", request)).isInstanceOf(ValidationException.class);
        assertThat(http.capturedCount()).isZero();
        String tag = "  " + "x".repeat(62) + "   y  ";
        request.setTags(List.of(tag));
        documents.createFromTemplate("t", request);
        assertThat(http.lastCaptured().getJsonBody()).contains(tag).doesNotContain("require_signature_image");
    }

    @Test
    void signerSearchKeepsFiltersSeparateFromCredentials() {
        var http = new MockApiHttpClient().enqueue(200, "{\"data\":[]}", Map.of("X-Pagination-Page-Count", "3"))
                .enqueue(200, "{\"data\":[]}");
        var signers = new SignerResource(http);
        var filters = ListParams.builder().status("pending_signature,certificated").method("virtual")
                .tags("a,b").search("contract").extra("envelope_id", "env").sort("-name").page(2).perPage(5).build();
        assertThatThrownBy(() -> signers.searchDocumentsWithFilters("s", " ", filters))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> signers.searchDocumentsWithFiltersAsWorkspace("s",
                ListParams.builder().extra("signer-access-code", "code").build())).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> signers.searchDocumentsWithFiltersAsWorkspace("s",
                ListParams.builder().extra("envelope_id", 1).build())).isInstanceOf(ValidationException.class);
        assertThat(http.capturedCount()).isZero();
        var result = signers.searchDocumentsWithFilters("s/x", "code", filters);
        assertThat(result.getMeta().getLastPage()).isEqualTo(3);
        assertThat(http.lastCaptured().getMethod()).isEqualTo("GET");
        assertThat(http.lastCaptured().getPath()).isEqualTo("/signers/s%2Fx/documents/search");
        assertThat(http.lastCaptured().getQueryParams()).containsEntry("signer-access-code", "code")
                .containsEntry("page", 2).containsEntry("per-page", 5);
        signers.searchDocumentsWithFiltersAsWorkspace("s/x", filters);
        assertThat(http.lastCaptured().getQueryParams()).containsExactlyInAnyOrderEntriesOf(Map.of(
                "search", "contract", "envelope_id", "env", "tags", "a,b", "status", "pending_signature,certificated",
                "sort", "-name", "method", "virtual", "page", 2, "per-page", 5));
    }

    @Test
    void reportsMissingImagesForSingleAndBulkSignatures() {
        String refusal = """
                {"status":400,"code":"SignatureMissing","message":"A signature image is required"}
                """;
        var http = new MockApiHttpClient().enqueue(400, refusal).enqueue(400, refusal);
        assertThatThrownBy(() -> new AssignmentResource(http).sign("d", "a", "code", List.of()))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCode()).isEqualTo("SignatureMissing"));
        assertThatThrownBy(() -> new SignerResource(http).signMultiple("code", List.of("d", "other")))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCode()).isEqualTo("SignatureMissing"));
        assertThat(http.capturedCount()).isEqualTo(2);
    }

    @Test
    void requestsScrollInformationIndependentlyOfEnvelopeMembership() {
        var http = new MockApiHttpClient()
                .enqueue(200, "{\"status\":200,\"data\":{\"require_scroll_to_end\":false}}")
                .enqueue(200, "{\"status\":200,\"data\":{\"require_scroll_to_end\":true}}");
        var assignments = new AssignmentResource(http);
        assertThat(assignments.getForSignerTyped("c", null, null, false, true).getRequireScrollToEnd()).isFalse();
        assertThat(http.lastCaptured().getPath()).isEqualTo("/sign?signer-access-code=c&expand=require_scroll_to_end");
        assertThat(assignments.getForSignerTyped("c", null, "d", true, true).getRequireScrollToEnd()).isTrue();
        assertThat(http.lastCaptured().getPath())
                .isEqualTo("/sign?signer-access-code=c&document_id=d&expand=envelope,require_scroll_to_end");
    }

    @Test
    void sendsScrollDeclarationOnlyOnExplicitSignatureRequests() {
        var http = new MockApiHttpClient()
                .enqueue(200, "{\"status\":200,\"data\":{}}")
                .enqueue(200, "{\"status\":200,\"data\":[]}")
                .enqueue(200, "{\"status\":200,\"data\":{\"token\":\"op\"}}")
                .enqueue(200, "{\"status\":200,\"data\":{\"signerName\":\"Signer\"}}");
        var signers = new SignerResource(http);
        String query = "?signer-access-code=c%2B&scrolled_to_end=true";
        new AssignmentResource(http).sign("d", "a", "c+", List.of(), true);
        assertThat(http.lastCaptured().getPath()).isEqualTo("/documents/d/assignments/a" + query);
        assertThat(http.lastCaptured().getJsonBody()).isEqualTo("[]");
        signers.signMultiple("c+", List.of("d"), true);
        assertThat(http.lastCaptured().getPath()).isEqualTo("/signers/documents/sign-multiple" + query);
        assertThat(http.lastCaptured().getJsonBody()).isEqualTo("{\"document_ids\":[\"d\"]}");
        assertThat(signers.startCertificateSignature("c+", true)).isEqualTo("op");
        assertThat(http.lastCaptured().getPath()).isEqualTo("/signers/certificate/start" + query);
        assertThat(signers.completeCertificateSignature("c+", "op", true)).isEqualTo("Signer");
        assertThat(http.lastCaptured().getPath()).isEqualTo("/signers/certificate/complete" + query);
    }

    @Test
    void rejectsMalformedDownloadTokensBeforeSending() {
        var http = new MockApiHttpClient();
        var signers = new SignerResource(http);
        for (String token : new String[]{null, "a".repeat(63), "1".repeat(65), "A".repeat(64), "z".repeat(64)}) {
            assertThatThrownBy(() -> signers.downloadCertifiedCopy(token, true)).isInstanceOf(ValidationException.class);
            assertThatThrownBy(() -> signers.downloadCertifiedCopy(token, false)).isInstanceOf(ValidationException.class);
        }
        assertThat(http.capturedCount()).isZero();
    }

    @Test
    void workspaceIdentityOnlySendsChangedFields() throws Exception {
        var http = new MockApiHttpClient()
                .enqueue(200, "{\"status\":200,\"data\":{\"id\":null,\"address\":{\"line1\":null}}}")
                .enqueue(200, "{\"status\":200,\"data\":{\"id\":\"i\",\"address\":{\"postal_code\":\"01310000\"}}}");
        var workspaces = new WorkspaceResource(http);
        assertThat(workspaces.getIdentity("a/b").address().line1()).isNull();
        assertThat(http.lastCaptured().getPath()).isEqualTo("/accounts/a%2Fb/customer");
        assertThat(http.lastCaptured().getMethod()).isEqualTo("GET");
        Map<String, Object> changes = Map.of("taxpayer_id", "AB.345.678/0001-95",
                "address", Map.of("postal_code", "01310000"));
        var result = workspaces.updateIdentity("a/b", changes);
        assertThat(result.address().postalCode()).isEqualTo("01310000");
        assertThat(result.toString()).doesNotContain("01310000");
        assertThat(http.lastCaptured().getPath()).isEqualTo("/accounts/a%2Fb/customer");
        assertThat(http.lastCaptured().getMethod()).isEqualTo("PUT");
        var mapper = new ObjectMapper();
        assertThat(mapper.readTree(http.lastCaptured().getJsonBody())).isEqualTo(mapper.valueToTree(changes));
    }

    @Test
    void rejectsUnknownOrInvalidIdentityFieldsWithoutSending() {
        var http = new MockApiHttpClient();
        var workspaces = new WorkspaceResource(http);
        for (var changes : List.<Map<String, ?>>of(Map.of(), Map.of("id", "i"), Map.of("email", "invalid"),
                Map.of("taxpayer_id", "invalid"), Map.of("address", Map.of("unknown", "value")),
                Map.of("address", "text"), Map.of("phone_number", 123))) {
            assertThatThrownBy(() -> workspaces.updateIdentity("a", changes)).isInstanceOf(ValidationException.class);
        }
        assertThat(http.capturedCount()).isZero();
    }

    @Test
    void signerLanguageUsesOnlyTheQueryCodeAndReturnsTheSavedValue() {
        var http = new MockApiHttpClient()
                .enqueue(200, "{\"status\":200,\"data\":{\"language\":\"en\"}}")
                .enqueue(200, "{\"status\":200,\"data\":{\"id\":\"s\",\"language\":\"pt-BR\"}}");
        var signers = new SignerResource(http);
        assertThatThrownBy(() -> signers.setLanguage(" ", "en")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> signers.setLanguage("code", "fr")).isInstanceOf(ValidationException.class);
        assertThat(http.capturedCount()).isZero();
        assertThat(signers.setLanguage("a+b", "en-US")).isEqualTo("en");
        assertThat(http.lastCaptured().getMethod()).isEqualTo("PUT");
        assertThat(http.lastCaptured().getPath()).isEqualTo("/signers/language?signer-access-code=a%2Bb");
        assertThat(http.lastCaptured().getJsonBody()).isEqualTo("{\"language\":\"en-US\"}");
        assertThat(signers.getSelf("code").getLanguage()).isEqualTo("pt-BR");
    }

    @Test
    void signerConfirmationAcceptsTheCurrentEmptyResponse() throws Exception {
        var http = new MockApiHttpClient().enqueue(200, "{\"status\":200,\"data\":[]}");
        var signers = new SignerResource(http);
        assertThat(signers.confirmSignerData("doc", "secret", Map.of("email", "signer@example.invalid",
                "has_accepted_terms", true))).isNull();
        assertThat(new ObjectMapper().readTree(http.lastCaptured().getJsonBody())).isEqualTo(
                new ObjectMapper().readTree("{\"email\":\"signer@example.invalid\",\"has_accepted_terms\":true}"));
    }

    @Test
    void signerUpdatesCanClearContactsWithoutChangingOmittedFields() throws Exception {
        var http = new MockApiHttpClient().enqueue(200, "{\"status\":200,\"data\":{\"id\":\"signer\",\"email\":null,\"whatsapp_phone_number\":null}}");
        var signers = new SignerResource(http, "account");
        signers.update("signer", com.assinafy.sdk.request.UpdateSignerRequest.builder()
                .email("").whatsappPhoneNumber("").build());
        assertThat(new ObjectMapper().readTree(http.lastCaptured().getJsonBody())).isEqualTo(
                new ObjectMapper().readTree("{\"email\":\"\",\"whatsapp_phone_number\":\"\"}"));
        assertThatThrownBy(() -> signers.update("signer", com.assinafy.sdk.request.UpdateSignerRequest.builder()
                .email(" ").build())).isInstanceOf(ValidationException.class);
        assertThat(http.capturedCount()).isEqualTo(1);
    }

    @Test
    void findsAnExactSignerBeyondTheFirstSearchPageWithoutCreatingADuplicate() {
        var http = new MockApiHttpClient()
                .enqueue(200, "{\"status\":200,\"data\":[{\"id\":\"near-match\",\"email\":\"other@example.invalid\"}]}",
                        Map.of("X-Pagination-Page-Count", "2", "X-Pagination-Per-Page", "50"))
                .enqueue(200, "{\"status\":200,\"data\":[{\"id\":\"exact\",\"email\":\"SIGNER@example.invalid\"}]}",
                        Map.of("X-Pagination-Page-Count", "2"));
        var resource = new SignerResource(http, "account");
        assertThat(resource.findOrCreate(com.assinafy.sdk.request.CreateSignerRequest.builder()
                .fullName("Example").email("signer@example.invalid").build()).getId()).isEqualTo("exact");
        assertThat(http.getCaptured()).extracting(MockApiHttpClient.CapturedRequest::getMethod).containsExactly("GET", "GET");
        assertThat(http.capturedAt(0).getQueryParams()).containsEntry("page", 1).containsEntry("per-page", 50);
        assertThat(http.capturedAt(1).getQueryParams()).containsEntry("page", 2);
    }

    @Test
    void templateCopyReceiversDoNotParticipateInLocalSigningOrderChecks() {
        var http = new MockApiHttpClient().enqueue(200, "{\"status\":200,\"data\":{\"id\":\"doc\"}}");
        var request = CreateDocumentFromTemplateRequest.builder().signers(List.of(
                TemplateSigner.builder().id("signer").roleId("signing-role").step(1)
                        .verificationMethod("DigitalCertificate").build(),
                TemplateSigner.builder().id("receiver").roleId("copy-role").build())).build();
        new DocumentResource(http, "account").createFromTemplate("template", request);
        assertThat(http.lastCaptured().getJsonBody()).contains("\"step\":1", "\"role_id\":\"copy-role\"");
        assertThat(http.capturedCount()).isEqualTo(1);
    }

    @Test
    void supportsSignedRendersEnvelopeSearchAndRelatedDocumentExpansion() {
        var http = new MockApiHttpClient().enqueue(200, "image").enqueue(200, "image")
                .enqueue(200, "{\"status\":200,\"data\":[]}").enqueue(200, "{\"status\":200,\"data\":[]}")
                .enqueue(200, "{\"status\":200,\"data\":{\"resource\":\"document_contract\",\"document\":{\"id\":\"parent\"}}}");
        var docs = new DocumentResource(http, "account");
        docs.thumbnail("d/a", true);
        docs.downloadPage("d/a", "p/a", true);
        assertThat(http.capturedAt(0).getPath()).isEqualTo("/documents/d%2Fa/thumbnail?artifact=certificated");
        assertThat(http.capturedAt(1).getPath()).isEqualTo("/documents/d%2Fa/pages/p%2Fa/download?artifact=certificated");
        var signers = new SignerResource(http);
        signers.searchDocuments("s", "secret", null, "env");
        assertThat(http.lastCaptured().getQueryParams()).containsExactlyInAnyOrderEntriesOf(Map.of("signer-access-code", "secret", "envelope_id", "env"));
        signers.searchDocumentsAsWorkspace("s", "contract", "env");
        assertThat(http.lastCaptured().getQueryParams()).containsExactlyInAnyOrderEntriesOf(Map.of("search", "contract", "envelope_id", "env"));
        new ContractResource(http, "account").listRelated("doc", null, true);
        assertThat(http.lastCaptured().getQueryParams()).containsEntry("expand", "document");
    }
    @Test
    void webhookTestsAndOverlappingRotationPreserveNewResponseFields() {
        var http = new MockApiHttpClient()
                .enqueue(200, "{\"status\":200,\"data\":{\"id\":\"dispatch\",\"event\":\"webhook_test\",\"kind\":\"manual\",\"duration_ms\":12}}")
                .enqueue(200, "{\"status\":200,\"data\":{\"secret\":\"whsec_dGVzdA==\",\"previous_secret_expires_at\":\"2026-11-12T12:00:00Z\"}}");
        var resource = new WebhookResource(http, "a/b");
        assertThat(resource.testEndpoint("e/a").getDurationMs()).isEqualTo(12L);
        assertThat(http.lastCaptured().getPath()).isEqualTo("/accounts/a%2Fb/webhooks/endpoints/e%2Fa/test");
        assertThat(resource.rotateEndpointSecret("e/a", true).getPreviousSecretExpiresAt()).isEqualTo("2026-11-12T12:00:00Z");
        assertThat(http.lastCaptured().getPath()).isEqualTo("/accounts/a%2Fb/webhooks/endpoints/e%2Fa/secret/rotate");
        assertThat(http.lastCaptured().getJsonBody()).isEqualTo("{\"keep_previous\":true}");
    }

    @Test
    void binaryMockAlsoRejectsHeaderlessErrorEnvelopes() {
        var http = new MockApiHttpClient().enqueue(200, "{\"status\":403,\"message\":\"Forbidden\"}");
        assertThatThrownBy(() -> new SignerResource(http).downloadCertifiedCopy("a".repeat(64), false))
                .isInstanceOf(com.assinafy.sdk.exceptions.AuthenticationException.class);
    }
    @Test
    void preservesNewSignerAndDocumentFieldsAndExpansionQueries() {
        String document = """
                {"status":200,"data":{"id":"doc","envelope_id":"env","envelope":{"id":"env","name":"Agreement"},
                "current_signer":{"id":"signer","verification_method":"Email","notification_methods":["Email"],"completed":true},
                "is_signer_access_closed":true,"certified_copy":{"available":true,"notification_method":"Email","resends_left":null}}}
                """;
        var http = new MockApiHttpClient().enqueue(200, document).enqueue(200, document).enqueue(200, document);
        var details = new DocumentResource(http, "account").details("d/a", true);
        assertThat(details.getEnvelopeId()).isEqualTo("env");
        assertThat(details.getEnvelope().getName()).isEqualTo("Agreement");
        assertThat(http.lastCaptured().getQueryParams()).containsEntry("expand", "envelope_id,envelope");
        var signerView = new AssignmentResource(http).getForSignerTyped("secret+/", null, "d/a", true);
        assertThat(signerView.getCurrentSigner().getCompleted()).isTrue();
        assertThat(signerView.getCurrentSigner().getNotificationMethods()).containsExactly("Email");
        assertThat(signerView.getIsSignerAccessClosed()).isTrue();
        assertThat(signerView.getCertifiedCopy().getResendsLeft()).isNull();
        assertThat(http.lastCaptured().getPath()).isEqualTo("/sign?signer-access-code=secret%2B%2F&document_id=d%2Fa&expand=envelope");
        new SignerResource(http).getCurrentDocumentTyped("s/a", "secret", true);
        assertThat(http.lastCaptured().getPath()).isEqualTo("/signers/s%2Fa/document?signer-access-code=secret&expand=envelope");
    }

    @Test
    void preservesCreditCeilingsAndEmbeddedFlagsForAssignmentsAndTemplates() throws Exception {
        var http = new MockApiHttpClient().enqueue(200, "{\"status\":200,\"data\":{\"id\":\"a\"}}")
                .enqueue(200, "{\"status\":200,\"data\":{\"id\":\"d\"}}")
                .enqueue(200, "{\"status\":200,\"data\":{\"total_credits\":1}}");
        var reference = SignerReference.builder().id("s").embedded(true).build();
        var assignment = CreateAssignmentRequest.builder().signers(List.of(reference)).maxTotalCredits(new BigDecimal("1.25")).build();
        new AssignmentResource(http).create("doc", assignment);
        var json = new ObjectMapper().readTree(http.lastCaptured().getJsonBody());
        assertThat(json.get("max_total_credits").decimalValue()).isEqualByComparingTo("1.25");
        assertThat(json.get("signers").get(0).get("embedded").booleanValue()).isTrue();
        var template = CreateDocumentFromTemplateRequest.builder()
                .signers(List.of(TemplateSigner.builder().id("s").roleId("r").embedded(true).signAs("Party").build()))
                .teamId("team").requireSignatureImage(false).maxTotalCredits(BigDecimal.ZERO).build();
        var docs = new DocumentResource(http, "account");
        docs.createFromTemplate("t/a", template, null, "template-key");
        assertThat(http.lastCaptured().getPath()).isEqualTo("/accounts/account/templates/t%2Fa/documents");
        assertThat(http.lastCaptured().getIdempotencyKey()).isEqualTo("template-key");
        assertThat(http.lastCaptured().getJsonBody()).contains("\"team_id\":\"team\"", "\"embedded\":true", "\"max_total_credits\":0");
        assertThat(http.lastCaptured().getJsonBody()).contains("\"sign_as\":\"Party\"", "\"require_signature_image\":false");
        docs.estimateCostFromTemplate("template", template);
        assertThat(http.lastCaptured().getJsonBody()).contains("\"sign_as\":\"Party\"", "\"require_signature_image\":false");
        assertThat(http.lastCaptured().getJsonBody()).doesNotContain("team_id", "embedded", "max_total_credits", "\"id\"");
        template.setMaxTotalCredits(new BigDecimal("-1"));
        assertThatThrownBy(() -> docs.createFromTemplate("template", template)).isInstanceOf(ValidationException.class);
        reference.setVerificationMethod("IdDocumentFaceMatchBasic");
        assertThatThrownBy(() -> new AssignmentResource(http).create("doc", assignment)).isInstanceOf(ValidationException.class);
        assertThat(http.capturedCount()).isEqualTo(3);
    }

    @Test
    void workspaceUsageAndPartialPoliciesPreserveAllFields() throws Exception {
        var http = new MockApiHttpClient()
                .enqueue(200, "{\"status\":200,\"data\":{\"signing_features\":{\"Embed\":true,\"DigitalCertificate\":true}}}")
                .enqueue(200, "{\"status\":200,\"data\":{\"plan\":\"Pro\",\"type\":\"plan\",\"features\":[{\"id\":\"f\",\"code\":\"Teams\",\"name\":\"Teams\"}],\"documents_renewal_date\":\"2026-12-01\",\"balances\":{\"credits\":{\"balance\":1.25,\"limit\":null,\"spent\":2}}}}")
                .enqueue(200, "{\"status\":200,\"data\":{\"editable\":true,\"owners_receive_all\":true,\"events\":{\"SignerSigned\":false}}}")
                .enqueue(200, "{\"status\":200,\"data\":{\"editable\":true,\"owners_receive_all\":false,\"events\":{\"SignerSigned\":false}}}");
        var workspaces = new WorkspaceResource(http);
        assertThat(workspaces.get("a/b", true).getSigningFeatures()).containsEntry("Embed", true);
        assertThat(http.lastCaptured().getQueryParams()).containsEntry("expand", "signing_features");
        var usage = workspaces.getUsage("a/b");
        assertThat(usage.getType()).isEqualTo("plan");
        assertThat(usage.getFeatures().getFirst().code()).isEqualTo("Teams");
        assertThat(usage.getBalances().get("credits").getBalance()).isEqualByComparingTo("1.25");
        assertThat(usage.getBalances().get("credits").getLimit()).isNull();
        assertThat(workspaces.getNotificationPolicy("a/b").getEditable()).isTrue();
        assertThat(workspaces.updateNotificationPolicy("a/b", Map.of("owners_receive_all", false,
                "events", Map.of("SignerSigned", false))).getEvents().getSignerSigned()).isFalse();
        assertThat(new ObjectMapper().readTree(http.lastCaptured().getJsonBody())).isEqualTo(new ObjectMapper()
                .readTree("{\"owners_receive_all\":false,\"events\":{\"SignerSigned\":false}}"));
        assertThat(http.getCaptured()).extracting(MockApiHttpClient.CapturedRequest::getPath).containsExactly(
                "/accounts/a%2Fb", "/accounts/a%2Fb/usage", "/accounts/a%2Fb/notification-policy", "/accounts/a%2Fb/notification-policy");
    }

    @Test
    void pushPreferencesAndNotificationValidationUseTheirOwnCodes() {
        var http = new MockApiHttpClient().enqueue(200, "{\"status\":200,\"data\":{\"SignerViewed\":true}}")
                .enqueue(200, "{\"status\":200,\"data\":{\"SignerViewed\":false}}");
        var users = new UserResource(http);
        assertThat(users.getPushPreferences().getSignerViewed()).isTrue();
        assertThat(users.updatePushPreferences(Map.of("SignerViewed", false)).getSignerViewed()).isFalse();
        assertThat(http.lastCaptured().getPath()).isEqualTo("/users/self/push-preferences");
        assertThat(http.lastCaptured().getMethod()).isEqualTo("PUT");
        assertThat(http.lastCaptured().getJsonBody()).isEqualTo("{\"SignerViewed\":false}");
        assertThatThrownBy(() -> users.updatePushPreferences(Map.of("ContractRenewed", true))).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> users.updatePushPreferences(Map.of())).isInstanceOf(ValidationException.class);
        Map<String, Boolean> nullKey = new LinkedHashMap<>(); nullKey.put(null, true);
        assertThatThrownBy(() -> users.updateNotificationPreferences(nullKey)).isInstanceOf(ValidationException.class);
        var workspace = new WorkspaceResource(http);
        for (var bad : List.of(Map.<String, Object>of("editable", true), Map.<String, Object>of("events", Map.of("Unknown", true)),
                Map.<String, Object>of("owners_receive_all", "true"), Map.<String, Object>of("events", Map.of()))) {
            assertThatThrownBy(() -> workspace.updateNotificationPolicy("account", bad)).isInstanceOf(ValidationException.class);
        }
        assertThat(http.capturedCount()).isEqualTo(2);
    }

    @Test
    void signerBrandAndCertifiedCopyEndpointsUseOnlyTheSignerCredential() {
        var http = new MockApiHttpClient().enqueue(200, "{\"status\":200,\"data\":{\"account_name\":\"Example\",\"logo\":null}}")
                .enqueue(200, "image").enqueue(200, "{\"status\":200,\"data\":{\"available\":true,\"notification_method\":\"Email\",\"resends_left\":null,\"sent_to\":\"s***@example.invalid\"}}")
                .enqueue(200, "pdf").enqueue(200, "pdf-pades").enqueue(200, "{\"status\":200,\"data\":{\"available\":false}}");
        var signer = new SignerResource(http);
        assertThat(signer.getTheme("secret+/ ").getLogo()).isNull();
        signer.downloadLogo("secret");
        assertThat(http.lastCaptured().getAccept()).isEqualTo("*/*");
        assertThat(signer.resendCertifiedCopy("secret", "document").getNotificationMethod()).isEqualTo("Email");
        assertThat(http.lastCaptured().getJsonBody()).isEqualTo("{\"document_id\":\"document\"}");
        String token = "af09".repeat(16);
        signer.downloadCertifiedCopy(token, false);
        assertThat(http.lastCaptured().getAccept()).isEqualTo("*/*");
        signer.downloadCertifiedCopy(token, true);
        assertThat(signer.resendCertifiedCopyFromToken("token/part").getAvailable()).isFalse();
        assertThat(http.getCaptured()).extracting(MockApiHttpClient.CapturedRequest::getPath).containsExactly(
                "/sign/theme?signer-access-code=secret%2B%2F+", "/sign/logo?signer-access-code=secret",
                "/sign/certified-copy?signer-access-code=secret", "/signers/downloads/" + token,
                "/signers/downloads/" + token + "/pades", "/signers/downloads/token%2Fpart/resend");
    }
}
