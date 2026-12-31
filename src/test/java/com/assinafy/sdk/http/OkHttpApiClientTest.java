package com.assinafy.sdk.http;

import com.assinafy.sdk.exceptions.ApiException;
import com.assinafy.sdk.util.ResponseHandler;
import com.assinafy.sdk.exceptions.RateLimitException;
import com.assinafy.sdk.exceptions.ValidationException;
import com.assinafy.sdk.resources.WorkspaceResource;
import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import mockwebserver3.RecordedRequest;
import okhttp3.ConnectionSpec;
import okhttp3.TlsVersion;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;

import static org.assertj.core.api.Assertions.*;

/**
 * Wire-level tests for the real {@link OkHttpApiClient}, driven by an in-process
 * {@link MockWebServer}. These cover behaviour the hand-rolled mock cannot: auth header
 * selection, multipart shape, image content-type detection, header lowercasing and — most
 * importantly — that a non-2xx binary download throws instead of returning the error body.
 */
class OkHttpApiClientTest {

    private MockWebServer server;
    private String baseUrl;

    @BeforeEach
    void setUp() throws Exception {
        server = new MockWebServer();
        server.start();
        baseUrl = server.url("/v1").toString(); // e.g. http://localhost:PORT/v1
    }

    @AfterEach
    void tearDown() throws Exception {
        server.close();
    }

    private static MockResponse.Builder response(int status) {
        return new MockResponse.Builder().code(status);
    }

    private OkHttpApiClient withApiKey() {
        return new OkHttpApiClient(baseUrl, "secret-key", null, 5_000);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/public/documents/doc",
            "/public/documents/doc/send-token", "/documents/hash/verify", "/oauth/token", "/oauth/revoke",
            "/signers/workflow?signer-access-code=code", "/signers/approve?signer-access-code=code",
            "/signers/handoff?signer-access-code=code",
            "/signers/self?signer-access-code=code", "/sign?signer-access-code=code",
            "/signers/identity-verification?signer-access-code=code",
            "/signers/stop-reminders?signer-access-code=code", "/signers/language?signer-access-code=code",
            "/embed/sessions/token/exchange", "/signers/downloads/token", "/signers/downloads/token/pades",
            "/signers/downloads/token/resend", "/sign/theme?signer-access-code=code",
            "/sign/logo?signer-access-code=code", "/sign/certified-copy?signer-access-code=code",
            "/signers/signer/documents/doc/download/bundle"})
    void publicAndSignerEndpointsNeverReceiveWorkspaceCredentials(String path) throws Exception {
        for (boolean apiKey : new boolean[]{true, false}) {
            server.enqueue(response(200).body("{}").build());
            var transport = new OkHttpApiClient(baseUrl, apiKey ? "secret-key" : null, "secret-token", 5_000);
            transport.post(path, "{}");
            RecordedRequest request = server.takeRequest();
            assertThat(request.getHeaders().get("X-Api-Key")).isNull();
            assertThat(request.getHeaders().get("Authorization")).isNull();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"/signers/signer/documents", "/signers/signer/documents/search"})
    void signerQueryMapAlsoOmitsWorkspaceCredentials(String path) throws Exception {
        server.enqueue(response(200).body("{}").build());
        withApiKey().get(path, Map.of("signer-access-code", "code"));
        assertThat(server.takeRequest().getHeaders().get("X-Api-Key")).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/accounts/account/envelopes", "/documents/d/assignments",
            "/accounts/account/templates/t/documents"})
    void sendsIdempotencyKeyAsHeaderWithoutChangingBody(String path) throws Exception {
        server.enqueue(response(200).body("{}").build());
        withApiKey().post(path, "{\"name\":\"Agreement\"}", "case-sensitive-Key");
        RecordedRequest request = server.takeRequest();
        assertThat(request.getHeaders().get("Idempotency-Key")).isEqualTo("case-sensitive-Key");
        assertThat(request.getHeaders().get("X-Api-Key")).isEqualTo("secret-key");
        assertThat(request.getBody().utf8()).isEqualTo("{\"name\":\"Agreement\"}");
    }

    @Test
    void neverReplaysAnEmbedExchangeAfter503() throws Exception {
        server.enqueue(response(503).addHeader("Retry-After", "0").body("{}").build());
        server.enqueue(response(200).body("{}").build());
        assertThat(withApiKey().post("/embed/sessions/token/exchange", "{}").getStatusCode()).isEqualTo(503);
        assertThat(server.getRequestCount()).isEqualTo(1);
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {
            "/documents/d/scheduled-sends", "/accounts/a/scheduled-sends",
            "/documents/d/assignments/a/reset-expiration", "/accounts/a/scheduled-sends/s/cancel", "/accounts/a/scheduled-sends/s/send"})
    void neverReplaysScheduleOrExpirationChangesAfter503(String path) throws Exception {
        server.enqueue(response(503).addHeader("Retry-After", "0").body("{}").build());
        server.enqueue(response(200).body("{}").build());
        var transport = withApiKey();
        var result = path.endsWith("scheduled-sends") ? transport.post(path, "{}") : transport.put(path, null);
        assertThat(result.getStatusCode()).isEqualTo(503);
        assertThat(server.getRequestCount()).isEqualTo(1);
        assertThat(server.takeRequest().getHeaders().get("X-Api-Key")).isEqualTo("secret-key");
    }

    @Test
    void httpsRequiresTls12OrLater() {
        assertThat(withApiKey().client.connectionSpecs().stream().filter(ConnectionSpec::isTls).toList())
                .isNotEmpty()
                .allSatisfy(spec -> assertThat(spec.tlsVersions()).containsOnly(TlsVersion.TLS_1_3, TlsVersion.TLS_1_2));
    }

    @Test
    void getBinaryReturnsBytesOnSuccess() throws Exception {
        String body = "%PDF-1.4 hello";
        byte[] pdf = body.getBytes();
        server.enqueue(response(200)
                .addHeader("Content-Type", "application/pdf")
                .body(body)
                .build());

        byte[] result = withApiKey().getBinary("/documents/abc/download/original");

        assertThat(result).isEqualTo(pdf);
        RecordedRequest req = server.takeRequest();
        assertThat(req.getTarget()).isEqualTo("/v1/documents/abc/download/original");
        assertThat(req.getHeaders().get("Accept")).isEqualTo("*/*");
    }

    @Test
    void getBinaryThrowsApiExceptionWithMessageOnNon2xx() {
        server.enqueue(response(404)
                .addHeader("Content-Type", "application/json")
                .body("{\"status\":404,\"data\":null,\"message\":\"Documento não encontrado.\"}")
                .build());

        assertThatThrownBy(() -> withApiKey().getBinary("/documents/missing/download/original"))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> {
                    ApiException api = (ApiException) e;
                    assertThat(api.getStatusCode()).isEqualTo(404);
                    assertThat(api.getMessage()).isEqualTo("Documento não encontrado.");
                });
    }

    @Test
    void getBinaryRejectsErrorEnvelopeReturnedWithHttp200() {
        server.enqueue(response(200)
                .addHeader("Content-Type", "application/json")
                .body("{\"status\":404,\"message\":\"missing\",\"data\":null}")
                .build());

        assertThatThrownBy(() -> withApiKey().getBinary("/documents/missing/download/original"))
                .isInstanceOf(ApiException.class)
                .satisfies(error -> assertThat(((ApiException) error).getStatusCode()).isEqualTo(404));
    }

    @Test
    void getBinaryRejectsErrorEnvelopeWithMissingOrIncorrectContentType() {
        server.enqueue(response(200)
                .addHeader("Content-Type", "application/octet-stream")
                .body("{\"status\":404,\"message\":\"missing\",\"data\":null}")
                .build());

        assertThatThrownBy(() -> withApiKey().getBinary("/documents/missing/download/original"))
                .isInstanceOf(ApiException.class)
                .satisfies(error -> assertThat(((ApiException) error).getStatusCode()).isEqualTo(404));
    }

    @Test
    void apiKeySendsXApiKeyHeaderAndNoAuthorization() throws Exception {
        server.enqueue(response(200).body("{}").build());
        withApiKey().get("/accounts");

        RecordedRequest req = server.takeRequest();
        assertThat(req.getHeaders().get("X-Api-Key")).isEqualTo("secret-key");
        assertThat(req.getHeaders().get("Authorization")).isNull();
        assertThat(req.getHeaders().get("Accept")).isEqualTo("application/json");
        assertThat(req.getHeaders().get("User-Agent")).startsWith("assinafy-java-sdk/");
    }

    @Test
    void tokenSendsBearerAuthorizationAndNoApiKey() throws Exception {
        server.enqueue(response(200).body("{}").build());
        new OkHttpApiClient(baseUrl, null, "jwt-token", 5_000).get("/accounts");

        RecordedRequest req = server.takeRequest();
        assertThat(req.getHeaders().get("Authorization")).isEqualTo("Bearer jwt-token");
        assertThat(req.getHeaders().get("X-Api-Key")).isNull();
    }

    @Test
    void queryParamsDropNullsAndPercentEncode() throws Exception {
        server.enqueue(response(200).body("{}").build());
        Map<String, Object> params = new java.util.LinkedHashMap<>();
        params.put("search", "a b&c");
        params.put("page", 2);
        params.put("skipme", null);
        withApiKey().get("/accounts/acc/documents", params);

        RecordedRequest req = server.takeRequest();
        String path = req.getTarget();
        assertThat(path).contains("page=2");
        assertThat(path).contains("search=a%20b%26c");
        assertThat(path).doesNotContain("skipme");
    }

    @Test
    void multipartCarriesFileNameMetadataAndOmitsNullMetadata() throws Exception {
        server.enqueue(response(200).body("{}").build());
        withApiKey().postMultipart("/accounts/acc/documents", "c.pdf", "%PDF".getBytes(), "c.pdf", null);

        RecordedRequest req = server.takeRequest();
        assertThat(req.getHeaders().get("Content-Type")).startsWith("multipart/form-data");
        String body = req.getBody().utf8();
        assertThat(body).contains("name=\"file\"");
        assertThat(body).contains("name=\"name\"");
        assertThat(body).doesNotContain("name=\"metadata\"");

        server.enqueue(response(200).body("{}").build());
        withApiKey().postMultipart("/accounts/acc/documents", "c.pdf", "%PDF".getBytes(), "c.pdf", "{\"k\":\"v\"}");
        String body2 = server.takeRequest().getBody().utf8();
        assertThat(body2).contains("name=\"metadata\"");

        server.enqueue(response(200).body("{}").build());
        withApiKey().postMultipart("/accounts/acc/documents", "c.pdf", "%PDF".getBytes(), "c.pdf", null, "team", "Case-Key");
        RecordedRequest keyed = server.takeRequest();
        assertThat(keyed.getHeaders().get("Idempotency-Key")).isEqualTo("Case-Key");
        assertThat(keyed.getBody().utf8()).contains("name=\"team_id\"").doesNotContain("Case-Key");
    }

    @Test
    void responseLanguageIsIndependentOfTheSignerPreferenceAndCredential() throws Exception {
        var options = com.assinafy.sdk.AssinafyClientOptions.builder().baseUrl(baseUrl)
                .acceptLanguage("en-US, pt-BR").build();
        var client = com.assinafy.sdk.AssinafyClient.create("key", "account", options);
        server.enqueue(response(200).body("{\"status\":200,\"data\":{\"language\":\"pt-BR\"}}").build());
        assertThat(client.signers().setLanguage("code", "pt-BR")).isEqualTo("pt-BR");
        var headers = server.takeRequest().getHeaders();
        assertThat(headers.get("Accept-Language")).isEqualTo("en-US, pt-BR");
        assertThat(headers.get("X-Api-Key")).isNull();
        options.setAcceptLanguage("en\r\ninvalid");
        assertThatThrownBy(() -> new com.assinafy.sdk.AssinafyClient(options))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void teamVisibilityTravelsOnTheInitialUpload() throws Exception {
        server.enqueue(response(200).body("{\"status\":200,\"data\":{\"id\":\"d\",\"team_id\":\"team\"}}").build());
        var documents = new com.assinafy.sdk.resources.DocumentResource(withApiKey(), "account");
        var document = documents.upload(new byte[]{1}, "test.pdf", Map.of("key", "value"), null, "team");
        assertThat(document.getTeamId()).isEqualTo("team");
        var request = server.takeRequest();
        assertThat(request.getTarget()).isEqualTo("/v1/accounts/account/documents");
        assertThat(request.getBody().utf8()).contains("name=\"team_id\"\r\n\r\nteam\r\n", "name=\"metadata\"");
        assertThat(server.getRequestCount()).isOne();
    }

    @Test
    void multipartUsesEachSupportedDocumentMediaType() throws Exception {
        for (var format : Map.of("PDF", "application/pdf", "doc", "application/msword",
                "DOCX", "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "odt", "application/vnd.oasis.opendocument.text").entrySet()) {
            server.enqueue(response(200).body("{}").build());
            String name = "contract." + format.getKey();
            withApiKey().postMultipart("/accounts/acc/documents", name, new byte[]{1}, name, null);
            assertThat(server.takeRequest().getBody().utf8())
                    .contains("filename=\"" + name + "\"").contains("Content-Type: " + format.getValue());
        }
    }

    @Test
    void postSignatureDetectsJpegVsPng() throws Exception {
        server.enqueue(response(200).body("{}").build());
        byte[] jpeg = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00};
        withApiKey().postSignature("/signature?signer-access-code=x&type=signature", jpeg);
        assertThat(server.takeRequest().getHeaders().get("Content-Type")).isEqualTo("image/jpeg");

        server.enqueue(response(200).body("{}").build());
        byte[] png = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47};
        withApiKey().postSignature("/signature?signer-access-code=x&type=signature", png);
        assertThat(server.takeRequest().getHeaders().get("Content-Type")).isEqualTo("image/png");
    }

    @Test
    void patchSendsPatchMethodAndJsonBody() throws Exception {
        server.enqueue(response(200).body("{}").build());
        withApiKey().patch("/documents/d1", "{\"name\":\"New.pdf\"}");

        RecordedRequest req = server.takeRequest();
        assertThat(req.getMethod()).isEqualTo("PATCH");
        assertThat(req.getTarget()).isEqualTo("/v1/documents/d1");
        assertThat(req.getHeaders().get("Content-Type")).startsWith("application/json");
        assertThat(req.getBody().utf8()).isEqualTo("{\"name\":\"New.pdf\"}");
    }

    @Test
    void deleteWithBodySendsDeleteMethodAndJsonBody() throws Exception {
        server.enqueue(response(200).body("{}").build());
        withApiKey().delete("/accounts/acc", "{\"force\":true}");

        RecordedRequest req = server.takeRequest();
        assertThat(req.getMethod()).isEqualTo("DELETE");
        assertThat(req.getTarget()).isEqualTo("/v1/accounts/acc");
        assertThat(req.getBody().utf8()).isEqualTo("{\"force\":true}");
    }

    @Test
    void postFileSendsMultipartWithGivenPartNameAndContentType() throws Exception {
        server.enqueue(response(200).body("{}").build());
        withApiKey().postFile("/accounts/acc/logo", "file", "logo.png", new byte[]{(byte) 0x89, 'P', 'N', 'G'}, "image/png");

        RecordedRequest req = server.takeRequest();
        assertThat(req.getMethod()).isEqualTo("POST");
        assertThat(req.getHeaders().get("Content-Type")).startsWith("multipart/form-data");
        String body = req.getBody().utf8();
        assertThat(body).contains("name=\"file\"");
        assertThat(body).contains("filename=\"logo.png\"");
        assertThat(body).contains("Content-Type: image/png");
    }

    @Test
    void trailingSlashInBaseUrlIsNormalised() throws Exception {
        server.enqueue(response(200).body("{}").build());
        new OkHttpApiClient(server.url("/v1/").toString(), "k", null, 5_000).get("/accounts");
        // No double slash between base and path.
        assertThat(server.takeRequest().getTarget()).isEqualTo("/v1/accounts");
    }

    @Test
    void responseHeadersAreLowercasedForPaginationParsing() throws Exception {
        server.enqueue(response(200)
                .addHeader("X-Pagination-Total-Count", "42")
                .body("{}")
                .build());
        HttpRawResponse res = withApiKey().get("/accounts/acc/documents");
        // ResponseHandler.parsePaginationMeta looks these up in lowercase.
        assertThat(res.getHeaders()).containsKey("x-pagination-total-count");
        assertThat(res.getHeaders().get("x-pagination-total-count")).isEqualTo("42");
    }

    @Test
    void doesNotFollowRedirectsWithCredentials() throws Exception {
        server.enqueue(response(302)
                .addHeader("Location", "https://example.com/collect")
                .build());

        HttpRawResponse response = withApiKey().get("/accounts");

        assertThat(response.getStatusCode()).isEqualTo(302);
        assertThat(server.getRequestCount()).isEqualTo(1);
    }

    @Test
    void resourceIdsRemainOneEncodedPathSegmentOnTheWire() throws Exception {
        server.enqueue(response(200)
                .body("{\"status\":200,\"data\":{\"id\":\"a/b?c\"}}")
                .build());
        WorkspaceResource workspaces = new WorkspaceResource(withApiKey());

        workspaces.get("a/b?c");

        assertThat(server.takeRequest().getTarget()).isEqualTo("/v1/accounts/a%2Fb%3Fc");
        assertThatThrownBy(() -> workspaces.get(".."))
                .isInstanceOf(ValidationException.class);
        assertThat(server.getRequestCount()).isEqualTo(1);
    }

    @Test
    void bodylessJsonVerbsSendZeroLengthBody() throws Exception {
        server.enqueue(response(200).body("{}").build());

        withApiKey().put("/signers/accept-terms", null);

        RecordedRequest request = server.takeRequest();
        assertThat(request.getBodySize()).isZero();
        assertThat(request.getHeaders().get("Content-Type")).startsWith("application/json");
    }

    @Test
    void binaryDownloadsRequestBinaryMediaAndExposeErrorHeaders() throws Exception {
        server.enqueue(response(200).body("PDF").build());
        withApiKey().getBinary("/documents/d1/download/original", "application/pdf");
        assertThat(server.takeRequest().getHeaders().get("Accept"))
                .isEqualTo("application/pdf");

        server.enqueue(response(429)
                .addHeader("Retry-After", "12")
                .body("{\"message\":\"slow down\"}")
                .build());
        assertThatThrownBy(() -> withApiKey().getBinary("/documents/d1/download/original"))
                .isInstanceOf(ApiException.class)
                .satisfies(error -> assertThat(((ApiException) error).getResponseHeader("Retry-After"))
                        .isEqualTo("12"));
    }

    @Test
    void rateLimitedResponseExposesQuotaAndRetryAfter() throws Exception {
        server.enqueue(response(429)
                .addHeader("X-Rate-Limit-Limit", "120")
                .addHeader("X-Rate-Limit-Remaining", "0")
                .addHeader("X-Rate-Limit-Reset", "42")
                .addHeader("Retry-After", "42")
                .body("{\"status\":429,\"message\":\"Too Many Requests\",\"data\":null}")
                .build());
        HttpRawResponse raw = withApiKey().get("/documents/d1");

        assertThatThrownBy(() -> ResponseHandler.handle(raw, Object.class))
                .isInstanceOfSatisfying(RateLimitException.class, error -> {
                    assertThat(error.getRateLimitLimit()).hasValue(120);
                    assertThat(error.getRateLimitRemaining()).hasValue(0);
                    assertThat(error.getRateLimitReset()).hasValue(42);
                    assertThat(error.getRetryAfter()).hasValue(42);
                });

        ApiException withoutHeaders = new ApiException("x", 429, null,
                Map.of("Retry-After", "Wed, 21 Oct 2026 07:28:00 GMT"));
        assertThat(withoutHeaders.getRetryAfter()).isEmpty();
        assertThat(withoutHeaders.getRateLimitLimit()).isEmpty();
    }

    @Test
    void malformedCredentialsAreRefusedWithoutBeingEchoed() {
        for (String bad : new String[]{"private-value\n", "private value", "private-valu\u00e9"}) {
            assertThatThrownBy(() -> new OkHttpApiClient(baseUrl, bad, null, 5_000))
                    .isInstanceOf(IllegalArgumentException.class).hasMessageStartingWith("API key")
                    .hasMessageNotContaining("private");
            assertThatThrownBy(() -> new OkHttpApiClient(baseUrl, null, bad, 5_000))
                    .isInstanceOf(IllegalArgumentException.class).hasMessageStartingWith("Bearer token")
                    .hasMessageNotContaining("private");
        }
    }

    @Test
    void transportsShareOneConnectionPool() {
        assertThat(new OkHttpApiClient(baseUrl, "a", null, 5_000).client.connectionPool())
                .isSameAs(new OkHttpApiClient(baseUrl, null, "b", 9_000, false).client.connectionPool());
    }

    @Test
    void rejectsInvalidTransportConfiguration() {
        assertThatThrownBy(() -> new OkHttpApiClient("not-a-url", "k", null, 5_000))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new OkHttpApiClient("http://example.com/v1", "k", null, 5_000))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("HTTPS");
        assertThatThrownBy(() -> new OkHttpApiClient("http://127.example.com/v1", "k", null, 5_000))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("HTTPS");
        assertThatThrownBy(() -> new OkHttpApiClient("https://user:pass@example.invalid/v1", "k", null, 5_000))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("credentials");
        assertThatThrownBy(() -> new OkHttpApiClient(baseUrl, "k", null, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/accounts/a/webhooks/endpoints/e/secret/rotate",
            "/verify?signer-access-code=code", "/sign/certified-copy?signer-access-code=code",
            "/signers/certificate/start?signer-access-code=code",
            "/signers/approve?signer-access-code=code", "/signers/handoff?signer-access-code=code",
            "/documents/d/signers/s/replacement", "/documents/d/assignments",
            "/accounts/a/documents", "/accounts/a/envelopes", "/accounts/a/envelopes/e/documents",
            "/accounts/a/templates/t/documents",
            "/documents/d/assignments/a?signer-access-code=code&scrolled_to_end=true",
            "/signers/downloads/token/resend", "/oauth/token", "/oauth/revoke",
            "/signers/identity-verification?signer-access-code=code", "/signers/certificate/complete?signer-access-code=code",
            "/public/documents/d/send-token", "/documents/d/assignments/a/signers/s/resend",
            "/accounts/a/envelopes/e/signers/s/resend",
            "/accounts", "/accounts/a/signers", "/accounts/a/teams/t/members", "/accounts/a/webhooks/endpoints",
            "/documents/d/assignments/a/signers/s/embed-sessions", "/accounts/a/documents/d/contract/terminate"})
    void neverReplaysOutcomeChangingRequestsAfter503(String path) throws Exception {
        server.enqueue(response(503).addHeader("Retry-After", "0").body("{}").build());
        server.enqueue(response(200).body("{}").build());
        assertThat(withApiKey().post(path, "{}").getStatusCode()).isEqualTo(503);
        assertThat(server.getRequestCount()).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/signers/documents/sign-multiple", "/signers/documents/decline-multiple",
            "/documents/d/assignments/a/reject",
            "/documents/d/cancel"})
    void neverReplaysParticipantDecisionsAfter503(String path) throws Exception {
        server.enqueue(response(503).addHeader("Retry-After", "0").body("{}").build());
        server.enqueue(response(200).body("{}").build());
        var result = withApiKey().put(path + "?signer-access-code=c", "{}");
        assertThat(result.getStatusCode()).isEqualTo(503);
        assertThat(server.getRequestCount()).isOne();
    }

    @Test
    void routeRulesMatchWholePathsOnly() throws Exception {
        server.enqueue(response(503).addHeader("Retry-After", "0").body("{}").build());
        server.enqueue(response(200).body("{}").build());
        assertThat(withApiKey().get("/accounts/a/documents/d/verify").getStatusCode()).isEqualTo(200);
        assertThat(server.getRequestCount()).isEqualTo(2);
        assertThat(server.takeRequest().getHeaders().get("X-Api-Key")).isEqualTo("secret-key");
    }

    @ParameterizedTest
    @ValueSource(strings = {"/accounts/a/fields/f/validate", "/accounts/a/fields/validate-multiple",
            "/documents/d/assignments/a/signers/s/estimate-resend-cost", "/documents/d/assignments/estimate-cost"})
    void replaysACalculationAfter503WithZeroRetryAfter(String path) throws Exception {
        server.enqueue(response(503).addHeader("Retry-After", "0").body("{}").build());
        server.enqueue(response(200).body("{}").build());
        assertThat(withApiKey().post(path, "{}").getStatusCode()).isEqualTo(200);
        assertThat(server.getRequestCount()).isEqualTo(2);
    }
}
