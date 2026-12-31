package com.assinafy.sdk.resources;

import com.assinafy.sdk.exceptions.ValidationException;
import com.assinafy.sdk.helper.MockApiHttpClient;
import com.assinafy.sdk.models.Document;
import com.assinafy.sdk.models.DocumentActivity;
import com.assinafy.sdk.models.PaginatedResult;
import com.assinafy.sdk.models.Tag;
import com.assinafy.sdk.request.CreateDocumentFromTemplateRequest;
import com.assinafy.sdk.request.ListParams;
import com.assinafy.sdk.request.TemplateSigner;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

class DocumentResourceTest {
    @Test
    void invalidTagNamePreventsPartialChanges() {
        var names = List.of("Valid", "x".repeat(65));
        assertThatThrownBy(() -> resource.appendTags("d", names)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> resource.replaceTags("d", names)).isInstanceOf(ValidationException.class);
        assertThat(mock.capturedCount()).isZero();
    }

    @Test
    void transportsWithoutKeySupportRefuseTheKeyAndKeepOrdinaryUploads() throws Exception {
        var uploads = new java.util.concurrent.atomic.AtomicInteger();
        var transport = (com.assinafy.sdk.http.ApiHttpClient) java.lang.reflect.Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[]{com.assinafy.sdk.http.ApiHttpClient.class},
                (proxy, method, args) -> {
                    if (method.isDefault()) return java.lang.reflect.InvocationHandler.invokeDefault(proxy, method, args);
                    uploads.incrementAndGet();
                    return null;
                });
        assertThatThrownBy(() -> transport.postMultipart("/p", "a.pdf", new byte[]{1}, null, null, null, "key"))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThat(uploads).hasValue(0);
        transport.postMultipart("/p", "a.pdf", new byte[]{1}, null, null, null, null);
        assertThat(uploads).hasValue(1);
    }

    @Test
    void unsupportedTransportNeverDropsTeamVisibility() {
        var http = new MockApiHttpClient();
        var documents = new DocumentResource(http, "account");
        assertThatThrownBy(() -> documents.upload(new byte[]{1}, "test.pdf", null, null, " "))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> documents.upload(new byte[]{1}, "test.pdf", null, null, "team"))
                .hasCauseInstanceOf(UnsupportedOperationException.class);
        assertThat(http.capturedCount()).isZero();
    }


    private MockApiHttpClient mock;
    private DocumentResource resource;

    @BeforeEach
    void setUp() {
        mock = new MockApiHttpClient();
        resource = new DocumentResource(mock, "acc");
    }

    @Test
    void uploadPostsMultipartToAccountDocuments() {
        mock.enqueue(200, "{\"status\":200,\"data\":{\"id\":\"doc-1\",\"status\":\"uploaded\"}}");
        Document doc = resource.upload("%PDF-1.4 data".getBytes(), "contract.pdf");

        assertThat(mock.lastCaptured().getMethod()).isEqualTo("POST_MULTIPART");
        assertThat(mock.lastCaptured().getPath()).isEqualTo("/accounts/acc/documents");
        assertThat(doc.getId()).isEqualTo("doc-1");
    }

    @Test
    void uploadAcceptsEveryDocumentFormatCaseInsensitively() {
        for (String extension : List.of("PDF", "doc", "DOCX", "odt")) {
            mock.enqueue(200, "{\"status\":200,\"data\":{\"id\":\"document\"}}");
            assertThat(resource.upload(new byte[]{1}, "contract." + extension).getId()).isEqualTo("document");
        }
        assertThat(mock.capturedCount()).isEqualTo(4);
    }

    @Test
    void uploadRejectsUnsupportedFiles() {
        for (String name : List.of("image.png", "contract.exe", "docx")) {
            assertThatThrownBy(() -> resource.upload("data".getBytes(), name))
                    .isInstanceOf(ValidationException.class);
        }
        assertThat(mock.capturedCount()).isZero();
    }

    @Test
    void uploadRejectsMissingOrBlankServerIdentifier() {
        for (String data : List.of("{}", "{\"id\":\" \"}")) {
            mock.enqueue(200, "{\"status\":200,\"data\":" + data + "}");
            assertThatThrownBy(() -> resource.upload("%PDF-1.4 data".getBytes(), "contract.pdf"))
                    .isInstanceOf(com.assinafy.sdk.exceptions.AssinafyException.class)
                    .isNotInstanceOf(ValidationException.class)
                    .hasMessageContaining("document ID");
        }
        assertThat(mock.capturedCount()).isEqualTo(2);
    }

    @Test
    void uploadRejectsEmptyData() {
        assertThatThrownBy(() -> resource.upload(new byte[0], "contract.pdf"))
                .isInstanceOf(ValidationException.class);
        assertThat(mock.capturedCount()).isZero();
    }

    @Test
    void uploadIgnoresDiagnosticLoggerFailures() {
        mock.enqueue(200, "{\"status\":200,\"data\":{\"id\":\"doc-1\",\"status\":\"uploaded\"}}");

        Document document = new DocumentResource(mock, "acc", throwingLogger())
                .upload("%PDF-1.4 data".getBytes(), "contract.pdf");

        assertThat(document.getId()).isEqualTo("doc-1");
    }

    @Test
    void readinessPollingIgnoresDiagnosticLoggerFailures() {
        mock.enqueue(404, "{\"status\":404,\"message\":\"not ready\"}")
                .enqueue(200, "{\"status\":200,\"data\":{\"id\":\"doc-1\","
                        + "\"status\":\"metadata_ready\"}}");

        assertThat(new DocumentResource(mock, "acc", throwingLogger())
                .waitUntilReady("doc-1", 1_000, 1).getId()).isEqualTo("doc-1");
    }

    @Test
    void listDetailsDeleteAndStatusesUseDocumentedWires() {
        mock.enqueue(200, "{\"status\":200,\"data\":[{\"id\":\"doc-1\"}]}")
                .enqueue(200, "{\"status\":200,\"data\":{\"id\":\"doc-1\"}}")
                .enqueue(200, "{\"status\":200,\"data\":[]}")
                .enqueue(200, "{\"status\":200,\"data\":[{\"code\":\"uploaded\",\"deletable\":true}]}");

        resource.list();
        resource.details("doc-1");
        resource.delete("doc-1");
        resource.getStatuses();

        assertThat(mock.capturedAt(0).getMethod()).isEqualTo("GET");
        assertThat(mock.capturedAt(0).getPath()).isEqualTo("/accounts/acc/documents");
        assertThat(mock.capturedAt(1).getMethod()).isEqualTo("GET");
        assertThat(mock.capturedAt(1).getPath()).isEqualTo("/documents/doc-1");
        assertThat(mock.capturedAt(2).getMethod()).isEqualTo("DELETE");
        assertThat(mock.capturedAt(2).getPath()).isEqualTo("/documents/doc-1");
        assertThat(mock.capturedAt(3).getMethod()).isEqualTo("GET");
        assertThat(mock.capturedAt(3).getPath()).isEqualTo("/documents/statuses");
    }

    @Test
    void cancelPutsWithoutBodyAndReturnsTheKeptDocument() {
        mock.enqueue(200, "{\"status\":200,\"data\":{\"id\":\"doc/1\",\"status\":\"rejected_by_user\","
                + "\"is_closed\":true}}");

        Document document = resource.cancel("doc/1");

        assertThat(mock.lastCaptured().getMethod()).isEqualTo("PUT");
        assertThat(mock.lastCaptured().getPath()).isEqualTo("/documents/doc%2F1/cancel");
        assertThat(mock.lastCaptured().getJsonBody()).isNull();
        assertThat(document.getStatus()).isEqualTo("rejected_by_user");
    }

    @Test
    void cancelExposesTheRefusalCode() {
        mock.enqueue(409, "{\"status\":409,\"message\":\"Envelope open\",\"code\":\"EnvelopeOpen\"}");

        assertThatThrownBy(() -> resource.cancel("doc-1"))
                .isInstanceOfSatisfying(com.assinafy.sdk.exceptions.ApiException.class, e -> {
                    assertThat(e.getStatusCode()).isEqualTo(409);
                    assertThat(e.getCode()).isEqualTo("EnvelopeOpen");
                    assertThat(e.getFieldErrors()).isEmpty();
                });
    }

    @Test
    void cancelRejectsBlankIdBeforeSending() {
        assertThatThrownBy(() -> resource.cancel(" ")).isInstanceOf(ValidationException.class);
        assertThat(mock.capturedCount()).isZero();
    }

    @Test
    void parameterizedListAndGetAliasUseDocumentedWires() {
        mock.enqueue(200, "{\"status\":200,\"data\":[]}")
                .enqueue(200, "{\"status\":200,\"data\":{\"id\":\"doc-1\"}}");

        resource.list(ListParams.builder().page(2).perPage(5).build());
        assertThat(resource.get("doc-1").getId()).isEqualTo("doc-1");

        assertThat(mock.capturedAt(0).getPath()).isEqualTo("/accounts/acc/documents");
        assertThat(mock.capturedAt(0).getQueryParams())
                .containsEntry("page", 2).containsEntry("per-page", 5);
        assertThat(mock.capturedAt(1).getMethod()).isEqualTo("GET");
        assertThat(mock.capturedAt(1).getPath()).isEqualTo("/documents/doc-1");
    }

    @Test
    void downloadDefaultsToCertificatedArtifact() {
        mock.enqueue(200, "PDFBYTES");
        resource.download("doc-1");

        assertThat(mock.lastCaptured().getMethod()).isEqualTo("GET_BINARY");
        assertThat(mock.lastCaptured().getPath()).isEqualTo("/documents/doc-1/download/certificated");
    }

    @Test
    void activitiesParseObjectOriginWithoutFailing() {
        // Regression: origin is an object {ip, user-agent}, not a String.
        mock.enqueue(200, "{\"status\":200,\"data\":[{\"id\":1,\"event\":\"document_ready\","
                + "\"message\":\"ok\",\"payload\":[],"
                + "\"origin\":{\"ip\":\"1.2.3.4\",\"user-agent\":\"sdk/1.0\"},"
                + "\"created_at\":\"2026-01-01T00:00:00Z\"}]}");

        List<DocumentActivity> activities = resource.activities("doc-1");

        assertThat(mock.lastCaptured().getMethod()).isEqualTo("GET");
        assertThat(mock.lastCaptured().getPath()).isEqualTo("/documents/doc-1/activities");
        assertThat(activities).hasSize(1);
        assertThat(activities.get(0).getEvent()).isEqualTo("document_ready");
        assertThat(activities.get(0).getOrigin()).isNotNull();
        assertThat(activities.get(0).getOrigin().getIp()).isEqualTo("1.2.3.4");
        assertThat(activities.get(0).getOrigin().getUserAgent()).isEqualTo("sdk/1.0");
    }

    @Test
    void activitiesSupportSortingAndPagination() {
        mock.enqueue(200, "{\"status\":200,\"data\":[]}", Map.of(
                "x-pagination-current-page", "2",
                "x-pagination-per-page", "10",
                "x-pagination-total-count", "11",
                "x-pagination-page-count", "2"));

        PaginatedResult<DocumentActivity> activities = resource.activities("doc-1",
                ListParams.builder().sort("-id").page(2).perPage(10).build());

        assertThat(mock.lastCaptured().getQueryParams())
                .containsEntry("sort", "-id")
                .containsEntry("page", 2)
                .containsEntry("per-page", 10);
        assertThat(activities.getMeta().getTotal()).isEqualTo(11);
    }

    @Test
    void activitiesRejectUnsupportedSortBeforeSending() {
        assertThatThrownBy(() -> resource.activities("doc-1",
                ListParams.builder().sort("created_at").build()))
                .isInstanceOf(ValidationException.class);
        assertThat(mock.capturedCount()).isZero();
    }

    @Test
    void listTagsGetsDocumentTags() {
        mock.enqueue(200, "{\"status\":200,\"data\":[{\"id\":\"t1\",\"name\":\"Contracts\",\"color\":\"FF0000\"}]}");
        List<Tag> tags = resource.listTags("doc-1");

        assertThat(mock.lastCaptured().getMethod()).isEqualTo("GET");
        assertThat(mock.lastCaptured().getPath()).isEqualTo("/accounts/acc/documents/doc-1/tags");
        assertThat(tags).hasSize(1);
        assertThat(tags.get(0).getName()).isEqualTo("Contracts");
    }

    @Test
    void replaceTagsPutsTagNames() {
        mock.enqueue(200, "{\"status\":200,\"data\":[]}");
        resource.replaceTags("doc-1", List.of("Contracts", "Urgent"));

        assertThat(mock.lastCaptured().getMethod()).isEqualTo("PUT");
        assertThat(mock.lastCaptured().getPath()).isEqualTo("/accounts/acc/documents/doc-1/tags");
        assertThat(mock.lastCaptured().getJsonBody()).contains("tags").contains("Contracts").contains("Urgent");
    }

    @Test
    void tagRequestsAcceptAtMostOneThousandNames() {
        MockApiHttpClient http = new MockApiHttpClient();
        DocumentResource resource = new DocumentResource(http, "acc");
        List<String> tooMany = java.util.Collections.nCopies(1001, "Contracts");
        CreateDocumentFromTemplateRequest template = CreateDocumentFromTemplateRequest.builder()
                .signers(List.of(TemplateSigner.builder().roleId("role").id("signer").build()))
                .tags(tooMany).build();
        assertThatThrownBy(() -> resource.appendTags("d", tooMany)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> resource.replaceTags("d", tooMany)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> resource.createFromTemplate("t", template)).isInstanceOf(ValidationException.class);
        assertThat(http.capturedCount()).isZero();

        http.enqueue(200, "{\"status\":200,\"data\":[]}");
        resource.appendTags("d", tooMany.subList(0, 1000));
        assertThat(http.capturedCount()).isEqualTo(1);
    }

    @Test
    void appendTagsPreservesExistingNamedTag() {
        mock.enqueue(200, "{\"status\":200,\"data\":[{\"id\":\"tag-1\","
                + "\"name\":\"Contracts\"}]}");
        List<Tag> tags = resource.appendTags("doc-1", List.of("Contracts"));

        assertThat(tags).extracting(Tag::getId).containsExactly("tag-1");
        assertThat(mock.capturedCount()).isOne();
        assertThat(mock.lastCaptured().getMethod()).isEqualTo("POST");
        assertThat(mock.lastCaptured().getPath()).isEqualTo("/accounts/acc/documents/doc-1/tags");
        assertThat(mock.lastCaptured().getJsonBody()).contains("Contracts");
    }

    @Test
    void appendTagIdsResolvesBeforeChangingDocument() {
        mock.enqueue(200, "{\"status\":200,\"data\":[{\"id\":\"tag-1\","
                        + "\"name\":\"Contracts\"}],\"meta\":{\"current_page\":1,"
                        + "\"last_page\":1,\"per_page\":100,\"total\":1}}")
                .enqueue(200, "{\"status\":200,\"data\":[{\"id\":\"attached\","
                        + "\"name\":\"Contracts\"}]}");

        List<Tag> tags = resource.appendTagIds("doc-1", List.of("tag-1"));

        assertThat(tags).extracting(Tag::getName).containsExactly("Contracts");
        assertThat(mock.capturedAt(0).getMethod()).isEqualTo("GET");
        assertThat(mock.capturedAt(0).getPath()).isEqualTo("/accounts/acc/tags");
        assertThat(mock.capturedAt(1).getMethod()).isEqualTo("POST");
        assertThat(mock.capturedAt(1).getJsonBody()).contains("Contracts").doesNotContain("tag-1");
        assertThat(mock.getCaptured()).noneMatch(request -> "DELETE".equals(request.getMethod()));
    }

    @Test
    void replaceTagIdsRejectsUnknownIdBeforeChangingDocument() {
        mock.enqueue(200, "{\"status\":200,\"data\":[]}");

        assertThatThrownBy(() -> resource.replaceTagIds("doc-1", List.of("missing")))
                .isInstanceOf(com.assinafy.sdk.exceptions.AssinafyException.class);

        assertThat(mock.capturedCount()).isOne();
        assertThat(mock.lastCaptured().getMethod()).isEqualTo("GET");
    }

    @Test
    void replaceTagIdsResolvesIdsAndUsesTheDefaultAccount() {
        mock.enqueue(200, "{\"status\":200,\"data\":[{\"id\":\"tag-1\"," +
                        "\"name\":\"Contracts\"}]}")
                .enqueue(200, "{\"status\":200,\"data\":[{\"id\":\"tag-1\"," +
                        "\"name\":\"Contracts\"}]}");

        assertThat(resource.replaceTagIds("doc-1", List.of("tag-1")))
                .extracting(Tag::getName).containsExactly("Contracts");

        assertThat(mock.capturedAt(0).getPath()).isEqualTo("/accounts/acc/tags");
        assertThat(mock.capturedAt(1).getMethod()).isEqualTo("PUT");
        assertThat(mock.capturedAt(1).getPath())
                .isEqualTo("/accounts/acc/documents/doc-1/tags");
        assertThat(mock.capturedAt(1).getJsonBody())
                .contains("Contracts").doesNotContain("tag-1");
    }

    @Test
    void detachTagDeletesSpecificTag() {
        mock.enqueue(200, "{\"status\":200,\"data\":{\"detached\":true}}");
        resource.detachTag("doc-1", "t1");

        assertThat(mock.lastCaptured().getMethod()).isEqualTo("DELETE");
        assertThat(mock.lastCaptured().getPath()).isEqualTo("/accounts/acc/documents/doc-1/tags/t1");
    }

    private static com.assinafy.sdk.Logger throwingLogger() {
        return new com.assinafy.sdk.Logger() {
            @Override public void debug(String message, java.util.Map<String, Object> context) {
                throw new IllegalStateException("logger failed");
            }
            @Override public void info(String message, java.util.Map<String, Object> context) {
                throw new IllegalStateException("logger failed");
            }
            @Override public void warn(String message, java.util.Map<String, Object> context) {
                throw new IllegalStateException("logger failed");
            }
            @Override public void error(String message, java.util.Map<String, Object> context) {
                throw new IllegalStateException("logger failed");
            }
        };
    }

    @Test
    void explicitAccountWinsOverDefaultAndUploadMetadataReachesTheMultipartBody() {
        String tags = "{\"status\":200,\"data\":[{\"id\":\"tag-1\",\"name\":\"Contracts\"}]}";
        mock.enqueue(200, "{\"status\":200,\"data\":{\"id\":\"doc-1\"}}")
                .enqueue(200, "{\"status\":200,\"data\":[]}")
                .enqueue(200, tags).enqueue(200, tags).enqueue(200, tags)
                .enqueue(200, "{\"status\":200,\"data\":{\"detached\":true}}");

        resource.upload("%PDF-1.4 data".getBytes(), "contract.pdf", Map.of("source", "crm"), "x/y");
        assertThat(mock.lastCaptured().getMultipartData().getMetadata()).isEqualTo("{\"source\":\"crm\"}");
        assertThat(mock.lastCaptured().getMultipartData().getFileName()).isEqualTo("contract.pdf");
        resource.search(ListParams.builder().search("contract").build(), "x/y");
        resource.listTags("doc-1", "x/y");
        resource.replaceTags("doc-1", List.of("Contracts"), "x/y");
        resource.appendTags("doc-1", List.of("Contracts"), "x/y");
        resource.detachTag("doc-1", "tag-1", "x/y");

        assertThat(mock.getCaptured()).extracting(MockApiHttpClient.CapturedRequest::getMethod)
                .containsExactly("POST_MULTIPART", "GET", "GET", "PUT", "POST", "DELETE");
        assertThat(mock.getCaptured()).extracting(MockApiHttpClient.CapturedRequest::getPath).containsExactly(
                "/accounts/x%2Fy/documents", "/accounts/x%2Fy/documents/search",
                "/accounts/x%2Fy/documents/doc-1/tags", "/accounts/x%2Fy/documents/doc-1/tags",
                "/accounts/x%2Fy/documents/doc-1/tags", "/accounts/x%2Fy/documents/doc-1/tags/tag-1");
    }
}
