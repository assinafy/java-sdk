package com.assinafy.sdk.resources;

import com.assinafy.sdk.exceptions.ApiException;
import com.assinafy.sdk.exceptions.ValidationException;
import com.assinafy.sdk.helper.MockApiHttpClient;
import com.assinafy.sdk.models.enums.OAuthScope;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

class TeamResourceTest {
    private static final String TEAM = """
            {"id":"t","name":"Legal","visibility":"sender","member_ids":["u"],"created_at":"2026-12-10T12:00:00Z"}
            """;
    private static final String REACH = """
            {"user_id":"u","api_key":false,"oauth_grants":[{"id":"g","client":null,"workspace_wide":true}]}
            """;
    private final MockApiHttpClient http = new MockApiHttpClient();
    private final TeamResource teams = new TeamResource(http, "a/b", null);

    private void respond(String data) {
        http.enqueue(200, "{\"status\":200,\"message\":\"\",\"data\":" + data + "}");
    }

    private void sent(String method, String path, String json) throws Exception {
        var request = http.lastCaptured();
        assertThat(request.getMethod()).isEqualTo(method);
        assertThat(request.getPath()).isEqualTo(path);
        if (json == null) assertThat(request.getJsonBody()).isNull();
        else {
            var mapper = new ObjectMapper();
            assertThat(mapper.readTree(request.getJsonBody())).isEqualTo(mapper.readTree(json));
        }
    }

    @Test
    void movesTemplatesIncludingAnExplicitNullDestination() throws Exception {
        respond("{\"id\":\"tpl\",\"team_id\":\"t\"}");
        assertThat(teams.moveTemplate("tpl/x", "t", "other").getTeamId()).isEqualTo("t");
        sent("PUT", "/accounts/other/templates/tpl%2Fx/team", "{\"team_id\":\"t\"}");
        respond("{\"id\":\"tpl\",\"team_id\":null}");
        assertThat(teams.moveTemplate("tpl", null).getTeamId()).isNull();
        sent("PUT", "/accounts/a%2Fb/templates/tpl/team", "{\"team_id\":null}");
    }

    @Test
    void listsCreatesAndPartiallyUpdatesTeams() throws Exception {
        assertThat(OAuthScope.fromValue("teams:read")).isEqualTo(OAuthScope.TEAMS_READ);
        assertThat(OAuthScope.TEAMS_WRITE.getValue()).isEqualTo("teams:write");
        respond("[" + TEAM + "]");
        assertThat(teams.list().getFirst().memberIds()).containsExactly("u");
        sent("GET", "/accounts/a%2Fb/teams", null);
        respond(TEAM);
        assertThat(teams.create("Legal", "sender", "other").visibility()).isEqualTo("sender");
        sent("POST", "/accounts/other/teams", "{\"name\":\"Legal\",\"visibility\":\"sender\"}");
        respond(TEAM);
        assertThat(teams.update("t/x", null, "sender").name()).isEqualTo("Legal");
        sent("PUT", "/accounts/a%2Fb/teams/t%2Fx", "{\"visibility\":\"sender\"}");
    }

    @Test
    void distinguishesRefusalDeletionReassignmentAndRemovalOfRestrictions() throws Exception {
        http.enqueue(409, "{\"status\":409,\"message\":\"Team contains documents\"}");
        assertThatThrownBy(() -> teams.delete("t")).isInstanceOf(ApiException.class);
        sent("DELETE", "/accounts/a%2Fb/teams/t", null);
        respond("{\"deleted\":true}");
        teams.deleteAndMove("t", null);
        sent("DELETE", "/accounts/a%2Fb/teams/t?team_id=", null);
        respond("{\"deleted\":true}");
        teams.deleteAndMove("t", "other&x");
        sent("DELETE", "/accounts/a%2Fb/teams/t?team_id=other%26x", null);
        respond("{\"documents\":4,\"envelopes\":1,\"templates\":2}");
        var counts = teams.moveAll("t", null);
        assertThat(counts.documents()).isEqualTo(4);
        assertThat(counts.envelopes()).isOne();
        assertThat(counts.templates()).isEqualTo(2);
        sent("PUT", "/accounts/a%2Fb/teams/t/move", "{\"team_id\":null}");
    }

    @Test
    void movesDocumentsAndEnvelopesWithExplicitTargets() throws Exception {
        respond("{\"id\":\"d\",\"team_id\":\"t\"}");
        assertThat(teams.moveDocument("d/x", "t").getTeamId()).isEqualTo("t");
        sent("PUT", "/documents/d%2Fx/team", "{\"team_id\":\"t\"}");
        respond("{\"id\":\"e\",\"team_id\":null}");
        assertThat(teams.moveEnvelope("e/x", null).getTeamId()).isNull();
        sent("PUT", "/accounts/a%2Fb/envelopes/e%2Fx/team", "{\"team_id\":null}");
    }

    @Test
    void updatesMembershipAndOnlyTheRequestedVisibilityFlags() throws Exception {
        respond("{\"team\":" + TEAM + ",\"credentials\":[" + REACH + "]}");
        var added = teams.addMembers("t", List.of("u"));
        assertThat(added.credentials().getFirst().userId()).isEqualTo("u");
        assertThat(added.team().id()).isEqualTo("t");
        sent("POST", "/accounts/a%2Fb/teams/t/members", "{\"user_ids\":[\"u\"]}");
        respond(REACH);
        assertThat(teams.getCredentialReach("u/x").oauthGrants().getFirst().workspaceWide()).isTrue();
        sent("GET", "/accounts/a%2Fb/members/u%2Fx/credentials", null);
        respond(REACH);
        assertThat(teams.setCredentialReach("u", false, Map.of("g", true)).apiKey()).isFalse();
        sent("PUT", "/accounts/a%2Fb/members/u/credentials", "{\"api_key\":false,\"oauth_grants\":{\"g\":true}}");
        respond(REACH);
        teams.setCredentialReach("u", null, Map.of("g", false));
        sent("PUT", "/accounts/a%2Fb/members/u/credentials", "{\"oauth_grants\":{\"g\":false}}");
        respond(TEAM);
        teams.removeMember("t", "u/x");
        sent("DELETE", "/accounts/a%2Fb/teams/t/members/u%2Fx", null);
    }

    @Test
    void rejectsInvalidInputBeforeSending() {
        for (Runnable action : List.<Runnable>of(
                () -> teams.moveTemplate("..", null), () -> teams.moveTemplate("tpl", " "),
                () -> teams.create(null, "sender"), () -> teams.create("a".repeat(65), null),
                () -> teams.create("Legal", ""), () -> teams.update("t", null, null),
                () -> teams.addMembers("t", List.of()), () -> teams.addMembers("t", List.of(" ")),
                () -> teams.removeMember("t", ".."), () -> teams.deleteAndMove("t", " "),
                () -> teams.moveAll("t", "t"), () -> teams.moveEnvelope("e", ""),
                () -> teams.setCredentialReach("u", null, Map.of("", false)),
                () -> teams.setCredentialReach("u", null, Map.of()),
                () -> teams.setCredentialReach("u", false, java.util.Collections.singletonMap("g", null)))) {
            assertThatThrownBy(action::run).isInstanceOf(ValidationException.class);
        }
        assertThat(http.capturedCount()).isZero();
    }
}
