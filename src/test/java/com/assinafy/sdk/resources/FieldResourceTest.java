package com.assinafy.sdk.resources;

import com.assinafy.sdk.exceptions.ValidationException;
import com.assinafy.sdk.helper.MockApiHttpClient;
import com.assinafy.sdk.helper.MockApiHttpClient.CapturedRequest;
import com.assinafy.sdk.models.FieldDefinition;
import com.assinafy.sdk.models.FieldType;
import com.assinafy.sdk.models.FieldValidationResult;
import com.assinafy.sdk.request.CreateFieldRequest;
import com.assinafy.sdk.request.UpdateFieldRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

class FieldResourceTest {

    private static final String FIELD_RESPONSE = "{\"status\":200,\"data\":{\"id\":\"f1\",\"name\":\"CPF\",\"type\":\"cpf\"}}";

    private MockApiHttpClient mock;
    private FieldResource resource;

    @BeforeEach
    void setUp() {
        mock = new MockApiHttpClient();
        resource = new FieldResource(mock, "acc");
    }

    @Test
    void createPostsToAccountFieldsEndpoint() {
        mock.enqueue(200, FIELD_RESPONSE);
        FieldDefinition field = resource.create(CreateFieldRequest.builder()
                .type("text")
                .name("Field Name")
                .build());

        assertThat(mock.lastCaptured().getMethod()).isEqualTo("POST");
        assertThat(mock.lastCaptured().getPath()).isEqualTo("/accounts/acc/fields");
        assertThat(field.getId()).isEqualTo("f1");
    }

    @Test
    void listAndGetUseAccountFieldPaths() {
        mock.enqueue(200, "{\"status\":200,\"data\":[{\"id\":\"f1\"}]}")
                .enqueue(200, "{\"status\":200,\"data\":[]}")
                .enqueue(200, FIELD_RESPONSE);

        resource.list();
        resource.list(com.assinafy.sdk.request.ListParams.builder().page(2).build());
        resource.get("f1");

        assertThat(mock.capturedAt(0).getMethod()).isEqualTo("GET");
        assertThat(mock.capturedAt(0).getPath()).isEqualTo("/accounts/acc/fields");
        assertThat(mock.capturedAt(1).getMethod()).isEqualTo("GET");
        assertThat(mock.capturedAt(1).getPath()).isEqualTo("/accounts/acc/fields");
        assertThat(mock.capturedAt(1).getQueryParams()).containsEntry("page", 2);
        assertThat(mock.capturedAt(2).getMethod()).isEqualTo("GET");
        assertThat(mock.capturedAt(2).getPath()).isEqualTo("/accounts/acc/fields/f1");
    }

    @Test
    void getRequiresFieldId() {
        assertThatThrownBy(() -> resource.get(""))
                .isInstanceOf(ValidationException.class);
        assertThat(mock.capturedCount()).isZero();
    }

    @Test
    void updatePutsToAccountFieldEndpoint() {
        mock.enqueue(200, FIELD_RESPONSE);
        resource.update("f1", UpdateFieldRequest.builder().name("New Name").build());

        assertThat(mock.lastCaptured().getMethod()).isEqualTo("PUT");
        assertThat(mock.lastCaptured().getPath()).isEqualTo("/accounts/acc/fields/f1");
        assertThat(mock.lastCaptured().getJsonBody()).contains("New Name");
    }

    @Test
    void updateRejectsNullRequestBeforeSending() {
        assertThatThrownBy(() -> resource.update("f1", null))
                .isInstanceOf(ValidationException.class);
        assertThat(mock.capturedCount()).isZero();
    }

    @Test
    void deleteCallsDelete() {
        mock.enqueue(200, "{}");
        resource.delete("f1");

        assertThat(mock.lastCaptured().getMethod()).isEqualTo("DELETE");
        assertThat(mock.lastCaptured().getPath()).isEqualTo("/accounts/acc/fields/f1");
    }

    @Test
    void validateWithSignerAccessCodeAppendsQueryParam() {
        mock.enqueue(200, "{\"status\":200,\"data\":{\"type\":\"email\",\"success\":true,\"error_message\":\"\"}}");
        FieldValidationResult result = resource.validate("f1", "value", "code 1");

        assertThat(mock.lastCaptured().getMethod()).isEqualTo("POST");
        assertThat(mock.lastCaptured().getPath())
                .isEqualTo("/accounts/acc/fields/f1/validate?signer-access-code=code+1");
        assertThat(result.getSuccess()).isTrue();
        assertThat(result.getType()).isEqualTo("email");
    }

    @Test
    void validateAsWorkspaceOmitsAccessCode() {
        mock.enqueue(200, "{\"status\":200,\"data\":{\"success\":true}}");
        resource.validateAsWorkspace("f1", "value");

        assertThat(mock.lastCaptured().getPath()).isEqualTo("/accounts/acc/fields/f1/validate");
        assertThat(mock.lastCaptured().getJsonBody()).isEqualTo("{\"value\":\"value\"}");
    }

    @Test
    void signerValidationRequiresAnAccessCodeAndNeverFallsBackToWorkspaceCredentials() {
        for (String code : new String[]{null, "", "  "}) {
            assertThatThrownBy(() -> resource.validate("f1", "value", code))
                    .isInstanceOf(ValidationException.class);
            assertThatThrownBy(() -> resource.validateMultiple(List.of(), code))
                    .isInstanceOf(ValidationException.class);
        }
        assertThat(mock.capturedCount()).isZero();
    }

    @Test
    void validateMultipleRejectsEntriesWithoutFieldIdOrValue() {
        assertThatThrownBy(() -> resource.validateMultipleAsWorkspace(List.of(Map.of("value", "v"))))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> resource.validateMultipleAsWorkspace(List.of(Map.of("field_id", "f1"))))
                .isInstanceOf(ValidationException.class);
        assertThat(mock.capturedCount()).isZero();
    }

    @Test
    void validateMultipleWithAccessCodeAppendsQueryParam() {
        mock.enqueue(200, "{\"status\":200,\"data\":[]}");
        resource.validateMultiple(List.of(Map.of("field_id", "f1", "value", "v")), "code");

        assertThat(mock.lastCaptured().getPath())
                .isEqualTo("/accounts/acc/fields/validate-multiple?signer-access-code=code");
    }

    @Test
    void validateMultipleSerialisesEntriesAndReturnsTypedList() {
        mock.enqueue(200, "{\"status\":200,\"data\":[{\"field_id\":\"f1\",\"type\":\"cpf\",\"success\":false,\"error_message\":\"bad\"}]}");
        List<FieldValidationResult> results =
                resource.validateMultipleAsWorkspace(List.of(Map.of("field_id", "f1", "value", "v")));

        assertThat(mock.lastCaptured().getMethod()).isEqualTo("POST");
        assertThat(mock.lastCaptured().getPath()).isEqualTo("/accounts/acc/fields/validate-multiple");
        assertThat(mock.lastCaptured().getJsonBody()).contains("field_id").contains("f1");
        assertThat(results).hasSize(1);
        assertThat(results.get(0).getFieldId()).isEqualTo("f1");
        assertThat(results.get(0).getSuccess()).isFalse();
    }

    @Test
    void listTypesHitsFieldTypesEndpoint() {
        mock.enqueue(200, "{\"status\":200,\"data\":[{\"type\":\"cpf\",\"name\":\"CPF\"}]}");
        List<FieldType> types = resource.listTypes();

        assertThat(mock.lastCaptured().getMethod()).isEqualTo("GET");
        assertThat(mock.lastCaptured().getPath()).isEqualTo("/field-types");
        assertThat(types).hasSize(1);
        assertThat(types.get(0).getType()).isEqualTo("cpf");
    }

    @Test
    void explicitAccountOverloadsRouteToRequestedAccount() {
        mock.enqueue(200, FIELD_RESPONSE)
                .enqueue(200, "{\"status\":200,\"data\":[]}")
                .enqueue(200, FIELD_RESPONSE)
                .enqueue(200, FIELD_RESPONSE)
                .enqueue(200, "{}")
                .enqueue(200, "{\"status\":200,\"data\":{\"success\":true}}")
                .enqueue(200, "{\"status\":200,\"data\":[]}");

        resource.create(CreateFieldRequest.builder().type("text").name("Name").build(), "other");
        resource.list(null, "other");
        resource.get("f1", "other");
        resource.update("f1", UpdateFieldRequest.builder().name("New Name").build(), "other");
        resource.delete("f1", "other");
        resource.validateAsWorkspace("f1", "value", "other");
        resource.validateMultipleAsWorkspace(List.of(), "other");

        assertThat(mock.getCaptured())
                .extracting(CapturedRequest::getMethod, CapturedRequest::getPath)
                .containsExactly(
                        tuple("POST", "/accounts/other/fields"),
                        tuple("GET", "/accounts/other/fields"),
                        tuple("GET", "/accounts/other/fields/f1"),
                        tuple("PUT", "/accounts/other/fields/f1"),
                        tuple("DELETE", "/accounts/other/fields/f1"),
                        tuple("POST", "/accounts/other/fields/f1/validate"),
                        tuple("POST", "/accounts/other/fields/validate-multiple"));
    }

    @Test
    void signerValidationOverloadsRouteToRequestedAccount() {
        mock.enqueue(200, "{\"status\":200,\"data\":{\"success\":true}}")
                .enqueue(200, "{\"status\":200,\"data\":[]}");

        resource.validate("f1", "value", "code", "other");
        resource.validateMultiple(List.of(Map.of("field_id", "f1", "value", "v")), "code", "other");

        assertThat(mock.getCaptured())
                .extracting(CapturedRequest::getMethod, CapturedRequest::getPath)
                .containsExactly(
                        tuple("POST", "/accounts/other/fields/f1/validate?signer-access-code=code"),
                        tuple("POST", "/accounts/other/fields/validate-multiple?signer-access-code=code"));
    }
}
