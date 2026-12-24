package com.assinafy.sdk.resources;

import com.assinafy.sdk.exceptions.AssinafyException;
import com.assinafy.sdk.exceptions.ValidationException;
import com.assinafy.sdk.helper.MockApiHttpClient;
import com.assinafy.sdk.models.NotificationPreferences;
import com.assinafy.sdk.models.AuthUser;
import com.assinafy.sdk.models.DocumentStatsRow;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserResourceTest {

    private static final String RESPONSE = "{\"status\":200,\"data\":{" +
            "\"DocumentCompleted\":false,\"SignerDeclined\":true,\"DocumentCancelled\":true," +
            "\"DocumentAboutToExpire\":true,\"DocumentExpired\":true," +
            "\"DocumentExpirationReset\":true,\"DocumentProcessingFailed\":true," +
            "\"TemplateProcessingFailed\":true,\"SignerWhatsappFailed\":true," +
            "\"ContractRenewalNotice\":true,\"ContractExpiring\":true," +
            "\"ContractExpired\":true,\"ContractRenewed\":true}}";

    @Test
    void failedInvitationEmailsBelongToEmailPreferencesAndWorkspacePolicyOnly() {
        var http = new MockApiHttpClient().enqueue(200, RESPONSE)
                .enqueue(200, "{\"status\":200,\"data\":{\"SignerEmailFailed\":false}}")
                .enqueue(200, "{\"status\":200,\"data\":{\"events\":{\"SignerEmailFailed\":true}}}");
        var users = new UserResource(http);
        assertThatThrownBy(() -> users.updatePushPreferences(Map.of("SignerEmailFailed", false)))
                .isInstanceOf(ValidationException.class);
        assertThat(http.capturedCount()).isZero();
        assertThat(users.getNotificationPreferences().getSignerEmailFailed()).isNull();
        assertThat(users.updateNotificationPreferences(Map.of("SignerEmailFailed", false)).getSignerEmailFailed()).isFalse();
        assertThat(http.lastCaptured().getJsonBody()).isEqualTo("{\"SignerEmailFailed\":false}");
        var policy = new WorkspaceResource(http).updateNotificationPolicy("a", Map.of("events", Map.of("SignerEmailFailed", true)));
        assertThat(policy.getEvents().getSignerEmailFailed()).isTrue();
        assertThat(http.lastCaptured().getJsonBody()).isEqualTo("{\"events\":{\"SignerEmailFailed\":true}}");
    }

    @Test
    void getsAndUpdatesNotificationPreferencesWithExactContractKeys() {
        MockApiHttpClient http = new MockApiHttpClient()
                .enqueue(200, RESPONSE)
                .enqueue(200, RESPONSE);
        UserResource users = new UserResource(http);

        NotificationPreferences current = users.getNotificationPreferences();
        NotificationPreferences updated = users.updateNotificationPreferences(
                Map.of("DocumentCompleted", false, "ContractRenewalNotice", true));

        assertThat(current.getDocumentCompleted()).isFalse();
        assertThat(updated.getSignerDeclined()).isTrue();
        assertThat(http.capturedAt(0).getMethod()).isEqualTo("GET");
        assertThat(http.capturedAt(0).getPath()).isEqualTo("/users/self/notification-preferences");
        assertThat(http.capturedAt(1).getMethod()).isEqualTo("PUT");
        assertThat(http.capturedAt(1).getPath()).isEqualTo("/users/self/notification-preferences");
        assertThat(http.capturedAt(1).getJsonBody())
                .contains("\"DocumentCompleted\":false", "\"ContractRenewalNotice\":true");
    }

    @Test
    void limitsPlanNoticesToPersonalEmailPreferences() {
        var http = new MockApiHttpClient().enqueue(200, """
                {"status":200,"data":{"PlanLimitNear":true,"PlanLimitReached":false}}
                """);
        var users = new UserResource(http);
        for (String code : List.of("PlanLimitNear", "PlanLimitReached")) {
            assertThatThrownBy(() -> users.updatePushPreferences(Map.of(code, true)))
                    .isInstanceOf(ValidationException.class);
            assertThatThrownBy(() -> new WorkspaceResource(http).updateNotificationPolicy(
                    "a", Map.of("events", Map.of(code, true)))).isInstanceOf(ValidationException.class);
        }
        assertThat(http.capturedCount()).isZero();
        var saved = users.updateNotificationPreferences(Map.of("PlanLimitNear", true, "PlanLimitReached", false));
        assertThat(saved.getPlanLimitNear()).isTrue();
        assertThat(saved.getPlanLimitReached()).isFalse();
        assertThat(http.lastCaptured().getJsonBody()).contains("\"PlanLimitNear\":true", "\"PlanLimitReached\":false");
    }

    @Test
    void rejectsEmptyUpdateAndUnknownKeysBeforeSending() {
        MockApiHttpClient http = new MockApiHttpClient().enqueue(200, RESPONSE);
        UserResource users = new UserResource(http);

        assertThatThrownBy(() -> users.updateNotificationPreferences(Map.of()))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> users.updateNotificationPreferences(Map.of("Unknown", true)))
                .isInstanceOf(ValidationException.class);
        assertThat(http.capturedCount()).isZero();
    }

    @Test
    void rejectsEmptyAuthenticatedUserPayload() {
        MockApiHttpClient http = new MockApiHttpClient()
                .enqueue(200, "{\"status\":200,\"data\":null}")
                .enqueue(200, "{\"status\":200,\"data\":{\"user\":null,\"accounts\":[]}}");
        UserResource users = new UserResource(http);

        assertThatThrownBy(users::get).isExactlyInstanceOf(AssinafyException.class);
        assertThatThrownBy(users::get).isExactlyInstanceOf(AssinafyException.class);
    }

    @Test
    void normalizesCurrentSandboxProfileAndMapsStatistics() {
        MockApiHttpClient http = new MockApiHttpClient()
                .enqueue(200, "{\"status\":200,\"data\":{\"user\":{" +
                        "\"id\":\"u1\",\"email\":\"user@example.invalid\"," +
                        "\"language\":\"en\",\"is_password_set\":true},\"accounts\":[]}}")
                .enqueue(200, "{\"status\":200,\"data\":[{" +
                        "\"period\":\"2026-08\",\"documents_uploaded\":3," +
                        "\"signature_requests_completed\":2}]}")
                .enqueue(200, "{\"status\":200,\"data\":[]}");
        UserResource users = new UserResource(http);

        AuthUser user = users.get();
        List<DocumentStatsRow> rows = users.stats("daily", "2026-08");
        assertThat(users.stats()).isEmpty();

        assertThat(http.capturedAt(0).getMethod()).isEqualTo("GET");
        assertThat(http.capturedAt(0).getPath()).isEqualTo("/users/self");
        assertThat(user.getId()).isEqualTo("u1");
        assertThat(user.getIsPasswordSet()).isTrue();
        assertThat(user.getLanguage()).isEqualTo("en");
        assertThat(rows).singleElement().satisfies(row -> {
            assertThat(row.getPeriod()).isEqualTo("2026-08");
            assertThat(row.getDocumentsUploaded()).isEqualTo(3);
            assertThat(row.getSignatureRequestsCompleted()).isEqualTo(2);
        });
        assertThat(http.capturedAt(1).getMethod()).isEqualTo("GET");
        assertThat(http.capturedAt(1).getPath()).isEqualTo("/users/self/stats");
        assertThat(http.capturedAt(1).getQueryParams())
                .containsEntry("granularity", "daily").containsEntry("month", "2026-08");
        assertThat(http.capturedAt(2).getPath()).isEqualTo("/users/self/stats");
        assertThat(http.capturedAt(2).getQueryParams())
                .containsEntry("granularity", "monthly").doesNotContainKey("month");
    }

    @Test
    void validatesStatisticsQueryBeforeSending() {
        MockApiHttpClient http = new MockApiHttpClient();
        UserResource users = new UserResource(http);

        assertThatThrownBy(() -> users.stats("weekly", null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> users.stats("daily", null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> users.stats("daily", "2026-13"))
                .isInstanceOf(ValidationException.class);
        assertThat(http.capturedCount()).isZero();
    }
}
