package com.assinafy.sdk.resources;

import com.assinafy.sdk.exceptions.ApiException;
import com.assinafy.sdk.exceptions.ValidationException;
import com.assinafy.sdk.helper.MockApiHttpClient;
import com.assinafy.sdk.models.DocumentRetention;
import com.assinafy.sdk.models.HiddenDocument;
import com.assinafy.sdk.request.ListParams;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RetentionResourceTest {
    private final MockApiHttpClient http = new MockApiHttpClient();
    private final RetentionResource retention = new RetentionResource(http, "a/b", null);

    private void respond(String data) {
        http.enqueue(200, "{\"status\":200,\"data\":" + data + "}");
    }

    private void sent(String method, String path, String body) {
        var request = http.lastCaptured();
        assertThat(request.getMethod()).isEqualTo(method);
        assertThat(request.getPath()).isEqualTo(path);
        assertThat(request.getJsonBody()).isEqualTo(body);
    }

    @Test
    void readsAndSavesCalendarPeriodsIncludingExplicitNull() {
        respond("{\"period\":null}");
        assertThat(retention.getPeriod().period()).isNull();
        sent("GET", "/accounts/a%2Fb/document-retention", null);
        for (String period : List.of("P3M", "P6M", "P12M", "P24M", "P60M")) {
            String body = "{\"period\":\"" + period + "\"}";
            respond(body);
            assertThat(retention.setPeriod(period, "other").period()).isEqualTo(period);
            sent("PUT", "/accounts/other/document-retention", body);
        }
        respond("{\"period\":null}");
        assertThat(retention.setPeriod(null).period()).isNull();
        sent("PUT", "/accounts/a%2Fb/document-retention", "{\"period\":null}");
    }

    @Test
    void readsKeepsAndRestoresWithNoRequestBody() {
        respond("{\"deletes_on\":\"2027-01-08\",\"kept\":false}");
        assertThat(retention.get("d/1")).isEqualTo(new DocumentRetention("2027-01-08", false));
        sent("GET", "/documents/d%2F1/retention", null);
        respond("{\"deletes_on\":null,\"kept\":true}");
        assertThat(retention.keep("d/1")).isEqualTo(new DocumentRetention(null, true));
        sent("PUT", "/documents/d%2F1/retention/keep", null);
        respond("{\"deletes_on\":null,\"kept\":true}");
        assertThat(retention.restore("d/1")).isEqualTo(new DocumentRetention(null, true));
        sent("PUT", "/accounts/a%2Fb/document-retention/hidden/d%2F1/restore", null);
    }

    @Test
    void pagesHiddenDocumentsAndPreservesUnnamedFiles() {
        http.enqueue(200, """
                {"status":200,"data":[{"id":"d","name":null,"hidden_on":"2027-01-08","erases_on":"2027-02-07"}]}
                """, Map.of("X-Pagination-Total-Count", "101", "X-Pagination-Page-Count", "2",
                "X-Pagination-Current-Page", "2", "X-Pagination-Per-Page", "100"));
        var page = retention.listHidden(ListParams.builder().page(2).perPage(100).build(), "other");
        sent("GET", "/accounts/other/document-retention/hidden", null);
        assertThat(http.lastCaptured().getQueryParams()).isEqualTo(Map.of("page", 2, "per-page", 100));
        assertThat(page.getMeta().getTotal()).isEqualTo(101);
        assertThat(page.getData()).containsExactly(new HiddenDocument("d", null, "2027-01-08", "2027-02-07"));
    }

    @Test
    void rejectsUnsupportedInputsLocally() {
        for (String period : List.of("", " P3M", "P1Y", "P0M", "p6m")) {
            assertThatThrownBy(() -> retention.setPeriod(period)).isInstanceOf(ValidationException.class);
        }
        assertThatThrownBy(() -> retention.getPeriod(" ")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> retention.restore("..")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> retention.keep(null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> retention.listHidden(ListParams.builder().perPage(101).build()))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> retention.listHidden(ListParams.builder().search("x").build()))
                .isInstanceOf(ValidationException.class);
        assertThat(http.capturedCount()).isZero();
    }

    @Test
    void preservesPlanAndErasureRefusals() {
        http.enqueue(403, "{\"status\":403,\"code\":\"PlanRestricted\"}");
        assertThatThrownBy(retention::getPeriod).isInstanceOfSatisfying(ApiException.class,
                failure -> assertThat(failure.getCode()).isEqualTo("PlanRestricted"));
        http.enqueue(410, "{\"status\":410,\"message\":\"Already erased\"}");
        assertThatThrownBy(() -> retention.restore("d", "other")).isInstanceOfSatisfying(ApiException.class,
                failure -> assertThat(failure.getStatusCode()).isEqualTo(410));
        sent("PUT", "/accounts/other/document-retention/hidden/d/restore", null);
    }
}
