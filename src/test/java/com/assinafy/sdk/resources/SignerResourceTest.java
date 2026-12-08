package com.assinafy.sdk.resources;

import com.assinafy.sdk.exceptions.AssinafyException;
import com.assinafy.sdk.exceptions.ValidationException;
import com.assinafy.sdk.helper.MockApiHttpClient;
import com.assinafy.sdk.models.PaginatedResult;
import com.assinafy.sdk.models.Signer;
import com.assinafy.sdk.request.CreateSignerRequest;
import com.assinafy.sdk.request.ListParams;
import com.assinafy.sdk.request.UpdateSignerRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.*;

class SignerResourceTest {

    private MockApiHttpClient mock;
    private SignerResource resource;

    private static final String EMPTY_LIST = "{\"status\":200,\"data\":[]}";
    private static final String SIGNER_123 = "{\"status\":200,\"data\":{\"id\":\"123\"}}";

    @BeforeEach
    void setUp() {
        mock = new MockApiHttpClient();
        resource = new SignerResource(mock, "test-account");
    }

    @Test
    void throwsWhenUpdatingWithoutSignerId() {
        assertThatThrownBy(() -> resource.update("", UpdateSignerRequest.builder().fullName("Test").build()))
                .isInstanceOf(ValidationException.class);
        assertThat(mock.capturedCount()).isZero();
    }

    @Test
    void throwsWhenDeletingWithoutSignerId() {
        assertThatThrownBy(() -> resource.delete(""))
                .isInstanceOf(ValidationException.class);
        assertThat(mock.capturedCount()).isZero();
    }

    @Test
    void throwsWhenNoAccountIdAvailable() {
        SignerResource noAccountResource = new SignerResource(mock);
        assertThatThrownBy(() -> noAccountResource.create(CreateSignerRequest.builder()
                .fullName("Test")
                .email("test@example.invalid")
                .build()))
                .isInstanceOf(ValidationException.class);
        assertThat(mock.capturedCount()).isZero();
    }

    @Test
    void rejectsInvalidEmail() {
        assertThatThrownBy(() -> resource.create(CreateSignerRequest.builder()
                .fullName("Test")
                .email("not-an-email")
                .build()))
                .isInstanceOf(ValidationException.class);
        assertThat(mock.capturedCount()).isZero();
    }

    @Test
    void rejectsInvalidWhatsappNumbersBeforeCreateOrUpdate() {
        assertThatThrownBy(() -> resource.create(CreateSignerRequest.builder()
                .fullName("Test")
                .whatsappPhoneNumber("55 48 99999-0000")
                .build()))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("E.164");
        assertThatThrownBy(() -> resource.update("123", UpdateSignerRequest.builder()
                .whatsappPhoneNumber("+0123")
                .build()))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("E.164");
        assertThat(mock.capturedCount()).isZero();
    }

    @Test
    void rejectsBlankEmailInsteadOfSerializingIt() {
        assertThatThrownBy(() -> resource.create(CreateSignerRequest.builder()
                .fullName("Test")
                .email("   ")
                .build()))
                .isInstanceOf(ValidationException.class);
        assertThat(mock.getCaptured()).isEmpty();
    }

    @Test
    void usesCustomAccountIdWhenProvided() {
        mock.enqueue(200, SIGNER_123);

        resource.create(CreateSignerRequest.builder()
                .fullName("Test")
                .email("test@example.invalid")
                .build(), "custom-account");

        assertThat(mock.capturedAt(0).getPath()).isEqualTo("/accounts/custom-account/signers");
    }

    @Test
    void usesDefaultAccountIdWhenCustomNotProvided() {
        mock.enqueue(200, SIGNER_123);

        resource.create(CreateSignerRequest.builder()
                .fullName("Test")
                .email("test@example.invalid")
                .build());

        assertThat(mock.capturedAt(0).getPath()).isEqualTo("/accounts/test-account/signers");
    }

    @Test
    void listPassesSearchViaQueryParams() {
        mock.enqueue(200, EMPTY_LIST);
        resource.list(ListParams.builder().search("john@example.invalid").build());

        MockApiHttpClient.CapturedRequest req = mock.lastCaptured();
        assertThat(req.getMethod()).isEqualTo("GET");
        assertThat(req.getPath()).isEqualTo("/accounts/test-account/signers");
        assertThat(req.getQueryParams()).containsEntry("search", "john@example.invalid");
    }

    @Test
    void defaultListOverloadUsesTheConfiguredAccountWithoutQueryParameters() {
        mock.enqueue(200, EMPTY_LIST);

        assertThat(resource.list().getData()).isEmpty();

        assertThat(mock.lastCaptured().getPath())
                .isEqualTo("/accounts/test-account/signers");
        assertThat(mock.lastCaptured().getQueryParams()).isEmpty();
    }

    @Test
    void getAndDeleteUseAccountSignerPath() {
        mock.enqueue(200, SIGNER_123)
                .enqueue(200, "{\"status\":200,\"data\":[]}");

        resource.get("123");
        resource.delete("123");

        assertThat(mock.capturedAt(0).getMethod()).isEqualTo("GET");
        assertThat(mock.capturedAt(0).getPath())
                .isEqualTo("/accounts/test-account/signers/123");
        assertThat(mock.capturedAt(1).getMethod()).isEqualTo("DELETE");
        assertThat(mock.capturedAt(1).getPath())
                .isEqualTo("/accounts/test-account/signers/123");
    }

    @Test
    void listReturnsParsedPaginationMeta() {
        Map<String, String> headers = Map.of(
                "x-pagination-current-page", "2",
                "x-pagination-per-page", "20",
                "x-pagination-total-count", "45",
                "x-pagination-page-count", "3"
        );
        mock.enqueue(200, "{\"status\":200,\"data\":[]}", headers);

        PaginatedResult<Signer> result = resource.list(ListParams.builder().page(2).build());
        assertThat(result.getMeta()).isNotNull();
        assertThat(result.getMeta().getCurrentPage()).isEqualTo(2);
        assertThat(result.getMeta().getPerPage()).isEqualTo(20);
        assertThat(result.getMeta().getTotal()).isEqualTo(45);
        assertThat(result.getMeta().getLastPage()).isEqualTo(3);
    }

    @Test
    void findByEmailReturnsNullWhenNoMatch() {
        mock.enqueue(200, EMPTY_LIST);
        Signer result = resource.findByEmail("nobody@example.invalid");
        assertThat(result).isNull();
    }

    @Test
    void findByEmailReturnsMatchingSigner() {
        mock.enqueue(200, "{\"status\":200,\"data\":[{\"id\":\"1\",\"full_name\":\"John\",\"email\":\"JOHN@EXAMPLE.INVALID\"}]}");
        Signer result = resource.findByEmail("john@example.invalid");
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo("1");
        assertThat(mock.lastCaptured().getMethod()).isEqualTo("GET");
        assertThat(mock.lastCaptured().getPath()).isEqualTo("/accounts/test-account/signers");
        assertThat(mock.lastCaptured().getQueryParams()).containsEntry("search", "john@example.invalid");
    }

    @Test
    void findOrCreateReusesExistingSignerByEmail() {
        mock.enqueue(200, "{\"status\":200,\"data\":[{\"id\":\"existing\",\"full_name\":\"John\",\"email\":\"john@example.invalid\"}]}");

        Signer result = resource.findOrCreate(CreateSignerRequest.builder()
                .fullName("John")
                .email("john@example.invalid")
                .governmentId("123.456.789-00")
                .build());

        assertThat(result.getId()).isEqualTo("existing");
        assertThat(mock.capturedCount()).isEqualTo(1);
    }

    @Test
    void createMapsPhoneToWhatsappPhoneNumber() {
        mock.enqueue(200, SIGNER_123);

        resource.create(CreateSignerRequest.builder()
                .fullName("John")
                .email("john@example.invalid")
                .phone("+15555550123")
                .build());

        String body = mock.capturedAt(0).getJsonBody();
        assertThat(body).contains("whatsapp_phone_number");
        assertThat(body).contains("+15555550123");
        assertThat(body).doesNotContain("\"phone\"");
    }

    @Test
    void listUsesHyphenatedPerPageParam() {
        mock.enqueue(200, EMPTY_LIST);
        resource.list(ListParams.builder().perPage(25).build());

        MockApiHttpClient.CapturedRequest req = mock.lastCaptured();
        assertThat(req.getQueryParams()).containsEntry("per-page", 25);
        assertThat(req.getQueryParams()).doesNotContainKey("per_page");
    }

    @Test
    void getSelfUrlEncodesSignerAccessCode() {
        mock.enqueue(200, SIGNER_123);
        resource.getSelf("abc def");
        assertThat(mock.lastCaptured().getMethod()).isEqualTo("GET");
        assertThat(mock.lastCaptured().getPath())
                .isEqualTo("/signers/self?signer-access-code=abc+def");
    }

    @Test
    void signMultiplePassesThroughSchemaValidEmptyAndBlankDocumentIds() {
        mock.enqueue(200, "{\"status\":200,\"data\":[]}")
                .enqueue(200, "{\"status\":200,\"data\":[]}");

        resource.signMultiple("code", java.util.List.of());
        resource.signMultiple("code", java.util.List.of(" "));

        assertThat(mock.capturedAt(0).getJsonBody()).isEqualTo("{\"document_ids\":[]}");
        assertThat(mock.capturedAt(1).getJsonBody()).isEqualTo("{\"document_ids\":[\" \"]}");
    }

    @Test
    void signMultipleRejectsNullDocumentIds() {
        assertThatThrownBy(() -> resource.signMultiple("code", null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> resource.signMultiple("code",
                java.util.Arrays.asList("d1", null)))
                .isInstanceOf(ValidationException.class);
        assertThat(mock.capturedCount()).isZero();
    }

    @Test
    void signMultiplePutsToCorrectEndpoint() {
        mock.enqueue(200, "{\"status\":200,\"data\":[]}");
        resource.signMultiple("code", java.util.List.of("d1", "d2"));
        assertThat(mock.lastCaptured().getMethod()).isEqualTo("PUT");
        assertThat(mock.lastCaptured().getPath())
                .isEqualTo("/signers/documents/sign-multiple?signer-access-code=code");
        assertThat(mock.lastCaptured().getJsonBody()).contains("d1").contains("d2");
    }

    @Test
    void declineMultipleIncludesDeclineReason() {
        mock.enqueue(200, "{\"status\":200,\"data\":[]}");
        resource.declineMultiple("code", java.util.List.of("d1"), "no");
        assertThat(mock.lastCaptured().getMethod()).isEqualTo("PUT");
        assertThat(mock.lastCaptured().getPath())
                .isEqualTo("/signers/documents/decline-multiple?signer-access-code=code");
        assertThat(mock.lastCaptured().getJsonBody()).contains("decline_reason").contains("no");
    }

    @Test
    void createSendsGovernmentIdAsGivenInOneRequest() {
        mock.enqueue(200, SIGNER_123);

        resource.create(CreateSignerRequest.builder()
                .fullName("John")
                .email("signer@example.invalid")
                .governmentId("123.456.789-00")
                .build());

        assertThat(mock.capturedCount()).isEqualTo(1);
        assertThat(mock.capturedAt(0).getJsonBody())
                .contains("\"government_id\":\"123.456.789-00\"")
                .doesNotContain("\"cpf\"", "metadata");
    }

    @Test
    @SuppressWarnings("deprecation")
    void deprecatedCpfCreateAliasUsesGovernmentIdWireField() {
        mock.enqueue(200, SIGNER_123);

        CreateSignerRequest request = CreateSignerRequest.builder().fullName("John").cpf("123").build();
        resource.create(request);

        assertThat(request.getCpf()).isEqualTo("123");
        assertThat(mock.lastCaptured().getJsonBody())
                .contains("\"government_id\":\"123\"")
                .doesNotContain("\"cpf\"");
    }

    @Test
    void updateSendsGovernmentIdAsGiven() {
        mock.enqueue(200, SIGNER_123);

        resource.update("123", UpdateSignerRequest.builder()
                .governmentId("390.533.447-05")
                .build());

        assertThat(mock.lastCaptured().getMethod()).isEqualTo("PUT");
        assertThat(mock.lastCaptured().getPath())
                .isEqualTo("/accounts/test-account/signers/123");
        assertThat(mock.lastCaptured().getJsonBody())
                .isEqualTo("{\"government_id\":\"390.533.447-05\"}");
    }

    @Test
    void workspaceDocumentListingSendsNoAccessCode() {
        mock.enqueue(200, "{\"status\":200,\"data\":[]}")
                .enqueue(200, "{\"status\":200,\"data\":[]}")
                .enqueue(200, "{\"status\":200,\"data\":[]}");

        resource.listDocumentsAsWorkspace("s1", ListParams.builder().page(2).build());
        resource.listDocumentsAsWorkspace("s1");
        resource.searchDocumentsAsWorkspace("s1", "contract");

        assertThat(mock.capturedAt(0).getPath()).isEqualTo("/signers/s1/documents");
        assertThat(mock.capturedAt(0).getQueryParams()).containsExactly(Map.entry("page", 2));
        assertThat(mock.capturedAt(1).getPath()).isEqualTo("/signers/s1/documents");
        assertThat(mock.capturedAt(1).getQueryParams()).isEmpty();
        assertThat(mock.capturedAt(2).getPath()).isEqualTo("/signers/s1/documents/search");
        assertThat(mock.capturedAt(2).getQueryParams()).containsExactly(Map.entry("search", "contract"));
    }

    @Test
    void accessCodeDocumentListingRejectsBlankCode() {
        for (String code : new String[]{null, "", " "}) {
            assertThatThrownBy(() -> resource.listDocuments("s1", code))
                    .isInstanceOf(ValidationException.class);
            assertThatThrownBy(() -> resource.searchDocuments("s1", code, "x"))
                    .isInstanceOf(ValidationException.class);
        }
        assertThat(mock.capturedCount()).isZero();
    }

    @Test
    @SuppressWarnings("deprecation")
    void deprecatedCpfUpdateAliasUsesGovernmentIdWireField() {
        mock.enqueue(200, SIGNER_123);

        UpdateSignerRequest request = UpdateSignerRequest.builder()
                .cpf("390.533.447-05")
                .build();
        resource.update("123", request);

        assertThat(request.getCpf()).isEqualTo("390.533.447-05");
        assertThat(mock.lastCaptured().getJsonBody())
                .contains("\"government_id\":\"390.533.447-05\"")
                .doesNotContain("\"cpf\"");
    }

    @Test
    void createWithoutEmailPostsDirectlyWithoutLookup() {
        // Email is optional per the API: a WhatsApp-only signer must be creatable.
        mock.enqueue(200, SIGNER_123);

        Signer signer = resource.create(CreateSignerRequest.builder()
                .fullName("WhatsApp Only")
                .whatsappPhoneNumber("+15555550123")
                .build());

        assertThat(signer.getId()).isEqualTo("123");
        assertThat(mock.capturedCount()).isEqualTo(1);
        assertThat(mock.lastCaptured().getMethod()).isEqualTo("POST");
        assertThat(mock.lastCaptured().getPath()).isEqualTo("/accounts/test-account/signers");
        assertThat(mock.lastCaptured().getJsonBody()).doesNotContain("\"email\"");
    }

    @Test
    void createWithEmailAlwaysPostsWithoutLookup() {
        mock.enqueue(200, SIGNER_123);

        resource.create(CreateSignerRequest.builder()
                .fullName("John")
                .email("john@example.invalid")
                .build());

        assertThat(mock.capturedCount()).isEqualTo(1);
        assertThat(mock.lastCaptured().getMethod()).isEqualTo("POST");
        assertThat(mock.lastCaptured().getPath()).isEqualTo("/accounts/test-account/signers");
    }

    @Test
    void createRequiresFullName() {
        assertThatThrownBy(() -> resource.create(CreateSignerRequest.builder()
                .email("john@example.invalid")
                .build()))
                .isInstanceOf(ValidationException.class);
        assertThat(mock.capturedCount()).isZero();
    }

    @Test
    void createRequiresNonblankIdInSuccessfulResponse() {
        mock.enqueue(200, "{\"status\":200,\"data\":null}")
                .enqueue(200, "{\"status\":200,\"data\":{\"id\":\" \"}}");
        CreateSignerRequest request = CreateSignerRequest.builder().fullName("John").build();

        assertThatThrownBy(() -> resource.create(request))
                .isExactlyInstanceOf(AssinafyException.class)
                .hasMessageContaining("no signer ID");
        assertThatThrownBy(() -> resource.create(request))
                .isExactlyInstanceOf(AssinafyException.class)
                .hasMessageContaining("no signer ID");
    }

    @Test
    void updateRequiresNonblankIdInSuccessfulResponse() {
        mock.enqueue(200, "{\"status\":200,\"data\":null}")
                .enqueue(200, "{\"status\":200,\"data\":{\"id\":\" \"}}");

        assertThatThrownBy(() -> resource.update("123", UpdateSignerRequest.builder().build()))
                .isExactlyInstanceOf(AssinafyException.class)
                .hasMessageContaining("no signer ID");
        assertThatThrownBy(() -> resource.update("123", UpdateSignerRequest.builder().build()))
                .isExactlyInstanceOf(AssinafyException.class)
                .hasMessageContaining("no signer ID");
    }

    @Test
    void acceptTermsSendsAccessCodeAsQueryParamWithNoBody() {
        // The endpoint authenticates via the signer-access-code query parameter and takes no body.
        mock.enqueue(200, "{\"status\":200,\"message\":\"\"}");
        resource.acceptTerms("code with space");

        assertThat(mock.lastCaptured().getMethod()).isEqualTo("PUT");
        assertThat(mock.lastCaptured().getPath())
                .isEqualTo("/signers/accept-terms?signer-access-code=code+with+space");
        assertThat(mock.lastCaptured().getJsonBody()).isNull();
    }

    @Test
    void stopRemindersIsRepeatableAndValidatesBeforeSending() {
        mock.enqueue(200, "{\"status\":200,\"message\":\"\",\"data\":[]}")
                .enqueue(200, "{\"status\":200,\"message\":\"\",\"data\":[]}");

        resource.stopReminders("code with space");
        resource.stopReminders("code with space");

        assertThat(mock.getCaptured()).allSatisfy(request -> {
            assertThat(request.getMethod()).isEqualTo("PUT");
            assertThat(request.getPath())
                    .isEqualTo("/signers/stop-reminders?signer-access-code=code+with+space");
            assertThat(request.getJsonBody()).isNull();
        });
        for (String code : new String[]{null, "", " "}) {
            assertThatThrownBy(() -> resource.stopReminders(code))
                    .isInstanceOf(ValidationException.class);
        }
        assertThat(mock.capturedCount()).isEqualTo(2);
    }

    @Test
    void confirmSignerDataEncodesAccessCode() {
        mock.enqueue(200, "{\"status\":200,\"data\":{}}");
        resource.confirmSignerData("doc", "code with space", Map.of("full_name", "Example Signer"));

        assertThat(mock.lastCaptured().getMethod()).isEqualTo("PUT");
        assertThat(mock.lastCaptured().getPath())
                .isEqualTo("/documents/doc/signers/confirm-data?signer-access-code=code+with+space");
        assertThat(mock.lastCaptured().getJsonBody()).contains("\"full_name\":\"Example Signer\"");
    }

    @Test
    void declineMultipleRequiresReason() {
        assertThatThrownBy(() -> resource.declineMultiple("code", java.util.List.of("d1"), ""))
                .isInstanceOf(ValidationException.class);
        assertThat(mock.capturedCount()).isZero();
    }

    @Test
    void declineMultiplePassesThroughBlankDocumentIdsAndRejectsNullItems() {
        mock.enqueue(200, "{\"status\":200,\"data\":[]}");

        resource.declineMultiple("code", java.util.List.of(" "), "no");

        assertThat(mock.lastCaptured().getJsonBody()).contains("\"document_ids\":[\" \"]");
        assertThatThrownBy(() -> resource.declineMultiple("code",
                java.util.Arrays.asList("d1", null), "no"))
                .isInstanceOf(ValidationException.class);
        assertThat(mock.capturedCount()).isEqualTo(1);
    }

    @Test
    void explicitAccountLookupsRouteToRequestedAccount() {
        mock.enqueue(200, EMPTY_LIST).enqueue(200, EMPTY_LIST).enqueue(200, SIGNER_123);

        assertThat(resource.findByEmail("john@example.invalid", "other")).isNull();
        Signer created = resource.findOrCreate(CreateSignerRequest.builder()
                .fullName("John").email("john@example.invalid").build(), "other");

        assertThat(created.getId()).isEqualTo("123");
        assertThat(mock.getCaptured()).extracting(r -> r.getMethod() + " " + r.getPath())
                .containsExactly("GET /accounts/other/signers", "GET /accounts/other/signers",
                        "POST /accounts/other/signers");
        assertThat(mock.capturedAt(0).getQueryParams()).containsEntry("search", "john@example.invalid");
    }

    @Test
    void findOrCreateNeverTreatsAnUndeliverableEmailAsADuplicate() {
        mock.enqueue(200, EMPTY_LIST)
                .enqueue(400, "{\"status\":400,\"code\":\"InvalidEmail\","
                        + "\"message\":\"Um signat\u00e1rio com este e-mail j\u00e1 existe.\"}");

        assertThatThrownBy(() -> resource.findOrCreate(CreateSignerRequest.builder()
                .fullName("John").email("john@example.invalid").build()))
                .isInstanceOfSatisfying(com.assinafy.sdk.exceptions.ApiException.class,
                        e -> assertThat(e.getCode()).isEqualTo("InvalidEmail"));
        assertThat(mock.capturedCount()).isEqualTo(2);
    }

    @Test
    void confirmSignerDataValidatesEmailBeforeSending() {
        assertThatThrownBy(() -> resource.confirmSignerData("doc", "code", Map.of("email", "not-an-email")))
                .isInstanceOf(ValidationException.class);
        assertThat(mock.capturedCount()).isZero();
    }

    @Test
    void confirmSignerDataPassesNationalWhatsappNumbersThrough() {
        mock.enqueue(200, EMPTY_LIST);

        resource.confirmSignerData("doc", "code", Map.of("whatsapp_phone_number", "5555550123"));

        assertThat(mock.lastCaptured().getJsonBody()).contains("\"whatsapp_phone_number\":\"5555550123\"");
    }

    @Test
    void confirmSignerDataSendsValidContacts() {
        mock.enqueue(200, EMPTY_LIST);

        assertThat(resource.confirmSignerData("doc", "code", Map.of("email", "john@example.invalid",
                "whatsapp_phone_number", "+15555550123"))).isNull();

        assertThat(mock.lastCaptured().getJsonBody())
                .contains("\"email\":\"john@example.invalid\"")
                .contains("\"whatsapp_phone_number\":\"+15555550123\"");
    }
}
