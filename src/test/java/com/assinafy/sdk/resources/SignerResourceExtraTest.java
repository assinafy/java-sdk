package com.assinafy.sdk.resources;

import com.assinafy.sdk.exceptions.ApiException;
import com.assinafy.sdk.helper.MockApiHttpClient;
import com.assinafy.sdk.models.Document;
import com.assinafy.sdk.models.PaginatedResult;
import com.assinafy.sdk.models.Signer;
import com.assinafy.sdk.request.CreateSignerRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.*;

/** Coverage for the signer self-service, binary and access-code-encoding methods. */
class SignerResourceExtraTest {

    private MockApiHttpClient http;
    private SignerResource signers;

    @BeforeEach
    void setUp() {
        http = new MockApiHttpClient();
        signers = new SignerResource(http, "acc");
    }

    @Test
    void searchDocumentsHitsSearchPathWithAccessCode() {
        http.enqueue(200, "{\"status\":200,\"data\":[{\"id\":\"d1\"}]}");
        PaginatedResult<Document> res = signers.searchDocuments("s1", "code1", "invoice");
        assertThat(http.lastCaptured().getMethod()).isEqualTo("GET");
        assertThat(http.lastCaptured().getPath()).isEqualTo("/signers/s1/documents/search");
        assertThat(http.lastCaptured().getQueryParams())
                .containsEntry("signer-access-code", "code1")
                .containsEntry("search", "invoice");
        assertThat(res.getData()).hasSize(1);
    }

    @Test
    void uploadSignatureOmitsTypeWhenBlankAndAppendsReuse() {
        http.enqueue(200, "{\"status\":200,\"data\":[]}");
        signers.uploadSignature("code1", null, new byte[]{(byte) 0x89, 'P', 'N', 'G'}, true);
        // type omitted (null); reuse appended.
        assertThat(http.lastCaptured().getPath()).isEqualTo("/signature?signer-access-code=code1&reuse=true");
    }

    @Test
    void confirmSignerDataReturnsSigner() {
        http.enqueue(200, "{\"status\":200,\"data\":{\"id\":\"s1\",\"full_name\":\"Normalised\"}}");
        Signer s = signers.confirmSignerData("d1", "code1", Map.of("full_name", "Normalised"));
        assertThat(http.lastCaptured().getMethod()).isEqualTo("PUT");
        assertThat(http.lastCaptured().getPath())
                .isEqualTo("/documents/d1/signers/confirm-data?signer-access-code=code1");
        assertThat(s.getFullName()).isEqualTo("Normalised");
    }

    @Test
    void findOrCreateReturnsExistingSignerWhenApiRejectsDuplicateEmailWith400() {
        // Live API returns 400 (not 409) for a duplicate email. Pre-check (findByEmail via search)
        // misses here (empty), then the POST 400s; the SDK re-queries and returns the existing signer.
        http.enqueue(200, "{\"status\":200,\"data\":[]}");                       // pre-check findByEmail -> none
        http.enqueue(400, "{\"status\":400,\"message\":\"Um signatário com este e-mail já existe.\"}"); // POST create -> duplicate
        http.enqueue(200, "{\"status\":200,\"data\":[{\"id\":\"existing\",\"full_name\":\"Dup\",\"email\":\"dup@example.invalid\"}]}"); // re-query finds it
        Signer s = signers.findOrCreate(
                CreateSignerRequest.builder().fullName("Dup").email("dup@example.invalid")
                        .governmentId("400.676.228-36").build());
        assertThat(s.getId()).isEqualTo("existing");
        assertThat(http.capturedCount()).isEqualTo(3);
    }

    @Test
    void findOrCreateDoesNotHideUnrelatedValidationErrors() {
        http.enqueue(200, "{\"status\":200,\"data\":[]}");
        http.enqueue(400, "{\"status\":400,\"message\":\"Invalid signer data\"}");

        assertThatThrownBy(() -> signers.findOrCreate(
                CreateSignerRequest.builder().fullName("Dup").email("dup@example.invalid").build()))
                .isInstanceOf(ApiException.class);
        assertThat(http.capturedCount()).isEqualTo(2);
    }

    @Test
    void uploadSignatureEncodesAccessCodeAndType() {
        http.enqueue(200, "{\"status\":200,\"data\":[]}");
        signers.uploadSignature("a b", "signature", new byte[]{(byte) 0x89, 'P', 'N', 'G'});
        assertThat(http.lastCaptured().getMethod()).isEqualTo("POST_SIGNATURE");
        assertThat(http.lastCaptured().getPath())
                .isEqualTo("/signature?signer-access-code=a+b&type=signature");
    }

    @Test
    void downloadSignatureBuildsTypedPathWithAccessCode() {
        http.enqueue(200, "PNGBYTES");
        byte[] img = signers.downloadSignature("code1", "initial");
        assertThat(http.lastCaptured().getMethod()).isEqualTo("GET_BINARY");
        assertThat(http.lastCaptured().getPath())
                .isEqualTo("/signature/initial?signer-access-code=code1");
        assertThat(new String(img)).isEqualTo("PNGBYTES");
    }

    @Test
    void downloadSignatureThrowsOnNon2xx() {
        http.enqueue(404, "{\"status\":404,\"message\":\"not found\",\"data\":null}");
        assertThatThrownBy(() -> signers.downloadSignature("code1", "signature"))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void downloadDocumentRequestsTheOriginalWithTheAccessCode() {
        http.enqueue(200, "ORIGINAL")
                .enqueue(200, "ORIGINAL");
        signers.downloadDocument("s1", "d1", null, "code1");
        byte[] original = signers.downloadDocument("s1", "d1", "original", "code1");
        for (int i = 0; i < 2; i++) {
            assertThat(http.capturedAt(i).getMethod()).isEqualTo("GET_BINARY");
            assertThat(http.capturedAt(i).getPath())
                    .isEqualTo("/signers/s1/documents/d1/download/original?signer-access-code=code1");
        }
        assertThat(new String(original)).isEqualTo("ORIGINAL");
    }

    @Test
    void downloadDocumentRejectsOtherArtifactsAndAMissingCodeBeforeSending() {
        for (String artifact : new String[]{"certificated", "certificate-page", "pades", "bundle", ""}) {
            assertThatThrownBy(() -> signers.downloadDocument("s1", "d1", artifact, "code1"))
                    .isInstanceOf(com.assinafy.sdk.exceptions.ValidationException.class)
                    .hasMessage("A signer access code can download only the original artifact");
        }
        assertThatThrownBy(() -> signers.downloadDocument("s1", "d1", "original", " "))
                .isInstanceOf(com.assinafy.sdk.exceptions.ValidationException.class);
        assertThat(http.capturedCount()).isZero();
    }

    @Test
    void getCurrentDocumentBuildsPathAndReturnsMap() {
        http.enqueue(200, "{\"id\":\"d1\",\"status\":\"pending\"}");
        Map<String, Object> doc = signers.getCurrentDocument("s1", "code1");
        assertThat(http.lastCaptured().getMethod()).isEqualTo("GET");
        assertThat(http.lastCaptured().getPath())
                .isEqualTo("/signers/s1/document?signer-access-code=code1");
        assertThat(doc).containsEntry("id", "d1");
    }

    @Test
    void getCurrentDocumentTypedReturnsTypedDocument() {
        http.enqueue(200, "{\"status\":200,\"data\":{\"id\":\"d1\"," +
                "\"status\":\"pending_signature\",\"assignment\":{\"id\":\"a1\"}}}");

        Document document = signers.getCurrentDocumentTyped("s1", "code 1");

        assertThat(document.getId()).isEqualTo("d1");
        assertThat(document.getStatus()).isEqualTo("pending_signature");
        assertThat(document.getAssignment().getId()).isEqualTo("a1");
        assertThat(http.lastCaptured().getPath())
                .isEqualTo("/signers/s1/document?signer-access-code=code+1");
    }

    @Test
    void distinguishesSignerReadAccessFromAnOmittedWorkspaceFlag() {
        http.enqueue(200, """
                {"status":200,"data":[{"is_readable":false},{"is_readable":true}]}
                """);
        http.enqueue(200, """
                {"status":200,"data":[{"id":"d1"}]}
                """);
        assertThat(signers.listDocuments("s", "code").getData())
                .extracting(Document::getIsReadable).containsExactly(false, true);
        assertThat(signers.listDocumentsAsWorkspace("s").getData().getFirst().getIsReadable()).isNull();
    }

    @Test
    void listDocumentsMergesAccessCodeIntoQuery() {
        http.enqueue(200, "{\"status\":200,\"data\":[]}",
                Map.of("x-pagination-total-count", "0"));
        PaginatedResult<Document> result = signers.listDocuments("s1", "code1");
        assertThat(http.lastCaptured().getMethod()).isEqualTo("GET");
        assertThat(http.lastCaptured().getPath()).isEqualTo("/signers/s1/documents");
        assertThat(http.lastCaptured().getQueryParams()).containsEntry("signer-access-code", "code1");
        assertThat(result.getData()).isEmpty();
    }

    @Test
    void verifyEmailSendsAccessCodeAsQueryParamAndCodeInBody() {
        // Auth via signer-access-code query param; the body carries only verification-code.
        http.enqueue(200, "{\"message\":\"Code verified successfully\"}");
        Map<String, Object> result = signers.verifyEmail("code1", "123456");
        assertThat(http.lastCaptured().getMethod()).isEqualTo("POST");
        assertThat(http.lastCaptured().getPath()).isEqualTo("/verify?signer-access-code=code1");
        String body = http.lastCaptured().getJsonBody();
        assertThat(body).contains("\"verification-code\"").contains("123456");
        assertThat(body).doesNotContain("signer-access-code");
        assertThat(result).containsEntry("message", "Code verified successfully");
    }

    @Test
    void createSendsGovernmentIdInTheCreateBody() {
        http.enqueue(200, "{\"status\":200,\"data\":{\"id\":\"s9\",\"full_name\":\"Maria\"}}");
        Signer s = signers.create(CreateSignerRequest.builder()
                .fullName("Maria")
                .whatsappPhoneNumber("+15555550123")
                .governmentId("12.ABC.345/01DE-35")
                .build());
        assertThat(http.capturedCount()).isEqualTo(1);
        assertThat(http.capturedAt(0).getJsonBody())
                .contains("\"full_name\":\"Maria\"")
                .contains("\"government_id\":\"12.ABC.345/01DE-35\"")
                .doesNotContain("\"cpf\"");
        assertThat(s.getId()).isEqualTo("s9");
    }

    @Test
    void uploadSignatureRejectsUnknownImageBytesBeforeSending() {
        assertThatThrownBy(() -> signers.uploadSignature("code1", "signature", new byte[]{1, 2, 3}))
                .isInstanceOf(com.assinafy.sdk.exceptions.ValidationException.class);
        assertThat(http.capturedCount()).isZero();
    }

    @Test
    void certificateSignatureRoundTripCarriesTheAccessCodeInQueryAndBody() {
        http.enqueue(200, "{\"status\":200,\"message\":\"\",\"data\":{\"token\":\"web-pki-token\"}}")
            .enqueue(200, "{\"status\":200,\"message\":\"\",\"data\":{\"signerName\":\"Maria Silva\"}}");

        String token = signers.startCertificateSignature("code1");
        String signerName = signers.completeCertificateSignature("code1", "signed-" + token);

        assertThat(token).isEqualTo("web-pki-token");
        assertThat(signerName).isEqualTo("Maria Silva");
        assertThat(http.capturedAt(0).getMethod()).isEqualTo("POST");
        assertThat(http.capturedAt(0).getPath())
                .isEqualTo("/signers/certificate/start?signer-access-code=code1");
        assertThat(http.capturedAt(0).getJsonBody()).isEqualTo("{\"signer-access-code\":\"code1\"}");
        assertThat(http.capturedAt(1).getPath())
                .isEqualTo("/signers/certificate/complete?signer-access-code=code1");
        assertThat(http.capturedAt(1).getJsonBody())
                .contains("\"signer-access-code\":\"code1\"")
                .contains("\"token\":\"signed-web-pki-token\"");
    }

    @Test
    void certificateSignatureRejectsBlankInputAndTokenlessResponses() {
        assertThatThrownBy(() -> signers.startCertificateSignature(" "))
                .isInstanceOf(com.assinafy.sdk.exceptions.ValidationException.class);
        assertThatThrownBy(() -> signers.completeCertificateSignature("code1", ""))
                .isInstanceOf(com.assinafy.sdk.exceptions.ValidationException.class);
        assertThat(http.capturedCount()).isZero();

        http.enqueue(200, "{\"status\":200,\"message\":\"\",\"data\":{}}");
        assertThatThrownBy(() -> signers.startCertificateSignature("code1"))
                .isInstanceOf(com.assinafy.sdk.exceptions.ValidationException.class)
                .hasMessageContaining("token");
    }
}
